package com.agilityhub.core.clubs.census.application;

import com.agilityhub.core.clubs.census.domain.*;
import com.agilityhub.core.clubs.dashboard.application.DashboardQuery;
import com.agilityhub.core.clubs.census.persistence.Member;
import com.agilityhub.core.clubs.census.persistence.LifecycleParts.*;
import com.agilityhub.core.clubs.census.persistence.leave.*;
import com.agilityhub.core.clubs.census.persistence.inactivity.*;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.platform.application.audit.*;
import com.agilityhub.core.shared.application.*;
import com.agilityhub.core.shared.domain.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.agilityhub.core.clubs.census.application.CensusValues.*;

/** S13 R-13-09/10/12/15: a decision fixes a date; only the scheduler changes ACTIVE to LEFT. */
@Service
public class LeaveRequestService {
    @org.springframework.beans.factory.annotation.Autowired private DogService dogs;
    private final com.agilityhub.core.identity.application.MigrationIdentityService migrationIdentities;
    private final CensusValidation validation;
    private final DashboardQuery dashboard;
    private final LeaveRequestRepository requests; private final InactivityPeriodRepository periods; private final CensusAccess census;
    private final LifecycleBookings bookings; private final InactivityPeriodService inactivity; private final CensusEvents events;
    private final MemberStatusService statuses; private final Clock clock; private final ClubClock local;
    public LeaveRequestService(LeaveRequestRepository requests, InactivityPeriodRepository periods, CensusAccess census, LifecycleBookings bookings,
            InactivityPeriodService inactivity, CensusEvents events, MemberStatusService statuses, Clock clock, ClubClock local, DashboardQuery dashboard,
            com.agilityhub.core.identity.application.MigrationIdentityService migrationIdentities, CensusValidation validation) {
        this.migrationIdentities = migrationIdentities;
        this.validation = validation;
        this.dashboard = dashboard;
        this.requests = requests; this.periods = periods; this.census = census; this.bookings = bookings; this.inactivity = inactivity;
        this.events = events; this.statuses = statuses; this.clock = clock; this.local = local;
    }
    public LeaveRequest get(String id) { return requests.findById(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND)); }
    public List<LeaveRequest> ofMember(String id) { return requests.ofMember(id); }
    private LocalDate today() { return local.today(TenantContext.require()); }
    private Member active(String id) {
        var member = census.mutableMember(id);
        if (!"ACTIVE".equals(member.status)) { throw new ApiException(ErrorCode.MEMBER_NOT_ACTIVE); }
        if (member.leaveDate != null) { throw new ApiException(ErrorCode.LEAVE_ALREADY_SCHEDULED); }
        return member;
    }
    private void date(LocalDate date) { if (date.isBefore(today())) { throw new ApiException(ErrorCode.LEAVE_DATE_INVALID); } }
    public void reason(String key, boolean admin) {
        if (key == null && admin) { return; }
        boolean allowed = ((List<?>) census.config().get("leave.reasons", List.class)).stream().map(CensusValues::map)
                .anyMatch(r -> Objects.equals(key, r.get("key")) && (admin || "MEMBER".equals(r.get("audience"))));
        if (!allowed) { throw new ApiException(ErrorCode.LEAVE_REASON_UNKNOWN); }
    }
    private LeaveEdit draft(String memberId, LocalDate date, String reason, LeaveSource source) {
        var e = new LeaveEdit(); var user = CurrentUser.current(); e.id = UUID.randomUUID().toString(); e.clubId = TenantContext.require(); e.memberId = memberId;
        e.source = source; e.origin = source == LeaveSource.PACK_EXPIRED ? LifecycleOrigin.SYSTEM
                : source == LeaveSource.ADMIN || user != null && user.impersonation() != null ? LifecycleOrigin.BACKOFFICE : LifecycleOrigin.APP;
        e.requestedAt = clock.instant(); e.requestedBy = InactivityPeriodService.requester(); e.requestedDate = date.toString(); e.reasonKey = reason;
        e.state = LeaveRequestState.PENDING; e.cancelledBookings = List.of(); e.createdAt = clock.instant(); e.updatedAt = clock.instant(); return e;
    }
    @Transactional
    @Audited(action = AuditAction.LEAVE_RESOLVED, entityType = "'LeaveRequest'", entity = "#result.id", member = "#memberId")
    public LeaveRequest request(String memberId, LocalDate requestedDate, String reasonKey, Integer nps, String comment) {
        census.members.lock(); active(memberId);
        if (requests.ofMember(memberId).stream().anyMatch(r -> r.state() == LeaveRequestState.PENDING)) { throw new ApiException(ErrorCode.LEAVE_ALREADY_REQUESTED); }
        date(requestedDate); reason(reasonKey, false);
        if (nps != null && !census.config().get("leave.npsEnabled", Boolean.class)) { throw new ApiException(ErrorCode.READ_ONLY); }
        var e = draft(memberId, requestedDate, reasonKey, LeaveSource.MEMBER); e.nps = nps; e.comment = comment;
        var result = changed(requests.insert(e.snapshot())); emit("LeaveRequested", result, Map.of()); return result;
    }
    @Transactional
    @Audited(action = AuditAction.LEAVE_RESOLVED, entityType = "'LeaveRequest'", entity = "#id")
    public LeaveRequest decide(String id, LifecycleDecision decision, LocalDate effectiveDate, String note) {
        census.members.lock(); var old = get(id);
        if (old.state() != LeaveRequestState.PENDING) { throw new ApiException(ErrorCode.LEAVE_INVALID_STATE); }
        var e = new LeaveEdit(old);
        if (decision == LifecycleDecision.APPROVED) {
            var effective = effectiveDate == null ? LocalDate.parse(e.requestedDate) : effectiveDate; date(effective); approve(e, active(e.memberId), effective, note);
        } else { e.state = LeaveRequestState.DENIED; e.decision = new LeaveRequest.Decision(clock.instant(), InactivityPeriodService.actor(), decision, null, note); }
        var result = save(e, old.version()); emit("LeaveResolved", result, Map.of("decision", decision)); return result;
    }
    @Transactional
    @Audited(action = AuditAction.LEAVE_RESOLVED, entityType = "'LeaveRequest'", entity = "#result.id", member = "#memberId")
    public LeaveRequest direct(String memberId, LocalDate effectiveDate, String reasonKey, String note) {
        census.members.lock(); var member = active(memberId); date(effectiveDate); reason(reasonKey, true);
        for (var pending : requests.ofMember(memberId)) {
            if (pending.state() == LeaveRequestState.PENDING) { cancelRequest(pending, LifecycleCanceller.ADMIN, LeaveCancelReason.ADMIN); }
        }
        var e = draft(memberId, effectiveDate, reasonKey, LeaveSource.ADMIN); approve(e, member, effectiveDate, note);
        var result = changed(requests.insert(e.snapshot())); emit("LeaveResolved", result, Map.of("decision", LifecycleDecision.APPROVED)); return result;
    }
    private void approve(LeaveEdit e, Member member, LocalDate effective, String note) {
        e.state = LeaveRequestState.APPROVED; e.decision = new LeaveRequest.Decision(clock.instant(), InactivityPeriodService.actor(), LifecycleDecision.APPROVED, effective.toString(), note);
        member.leaveDate = effective; member.leaveRequestId = e.id; census.members.save(member);
        e.cancelledBookings = sweep(e.memberId, effective); closePeriods(e.memberId, effective, false);
    }
    List<CancelledBooking> sweep(String memberId, LocalDate effective) {
        return bookings.inside(memberId, effective.plusDays(1), null, true, true).stream()
                .map(b -> new CancelledBooking(CancelledBookingType.valueOf(b.type()), b.id(), b.sessionDate().toString())).toList();
    }
    void closePeriods(String memberId, LocalDate effective, boolean execute) {
        for (var p : periods.ofMember(memberId)) { inactivity.closeForLeave(p.id(), effective, execute); }
    }
    @Transactional
    @Audited(action = AuditAction.LEAVE_RESOLVED, entityType = "'LeaveRequest'", entity = "#id")
    public void markExecuted(String id) {
        var old = get(id); if (old.executedAt() != null) { return; }
        var e = new LeaveEdit(old); e.executedAt = clock.instant(); save(e, old.version());
    }
    @Transactional
    @Audited(action = AuditAction.LEAVE_CANCELLED, entityType = "'LeaveRequest'", entity = "#id")
    public LeaveRequest withdraw(String id) {
        census.members.lock(); var old = get(id);
        if (old.state() == LeaveRequestState.CANCELLED) { return old; }
        if (old.state() != LeaveRequestState.PENDING) { throw new ApiException(ErrorCode.LEAVE_INVALID_STATE); }
        return cancelRequest(old, LifecycleCanceller.MEMBER, LeaveCancelReason.WITHDRAWN);
    }
    @Transactional
    @Audited(action = AuditAction.LEAVE_CANCELLED, entityType = "'Member'", entity = "#memberId", member = "#memberId")
    public void cancelPlanned(String memberId) { cancelPlanned(memberId, false); }
    void cancelPlanned(String memberId, boolean renewed) {
        census.members.lock(); var member = census.mutableMember(memberId);
        if (!"ACTIVE".equals(member.status) || member.leaveDate == null) { throw new ApiException(ErrorCode.NO_PLANNED_LEAVE); }
        if (member.leaveRequestId != null) { cancelRequest(get(member.leaveRequestId), renewed ? LifecycleCanceller.SYSTEM : LifecycleCanceller.ADMIN, renewed ? LeaveCancelReason.PACK_RENEWED : LeaveCancelReason.ADMIN); }
        member.leaveDate = null; member.leaveRequestId = null; census.members.save(member);
    }
    private LeaveRequest cancelRequest(LeaveRequest old, LifecycleCanceller by, LeaveCancelReason reason) {
        var e = new LeaveEdit(old); e.state = LeaveRequestState.CANCELLED; e.cancelledAt = clock.instant(); e.cancelledBy = by; e.cancelReason = reason;
        var result = save(e, old.version()); emit("LeaveCancelled", result, Map.of("by", by, "reason", reason)); return result;
    }
    @Transactional
    @Audited(action = AuditAction.MEMBER_STATUS_CHANGED, entityType = "'Member'", entity = "#id", member = "#id")
    public void reactivate(String id, String planId, String priceId, LocalDate nextInvoiceDate) {
        // Resolve references first, even when the member's state or billing input would fail later (E88).
        if (planId != null && census.references.plan(planId).isEmpty() || priceId != null && census.references.price(priceId).isEmpty()) { throw new ApiException(ErrorCode.NOT_FOUND); }
        census.members.lock(); var member = census.mutableMember(id);
        if (!"LEFT".equals(member.status)) { throw new ApiException(ErrorCode.MEMBER_NOT_LEFT); }
        if (census.enabled(Module.BILLING) && (planId == null || priceId == null || nextInvoiceDate == null)) { throw new ApiException(ErrorCode.VALIDATION_ERROR); }
        // R-13-16, E11-T15 round 2 (N1, ruling E156): never a date before the club's current month — S12's catch-up would bill every
        // month the member was LEFT (D10's drawer used to pre-fill the old one). The plan change's bound (MemberPlanChangeService).
        if (census.enabled(Module.BILLING) && nextInvoiceDate.isBefore(today().withDayOfMonth(1))) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, Map.of("fieldErrors", List.of(Map.of("field", "nextInvoiceDate", "code", "INVALID_VALUE"))));
        }
        if (planId != null && priceId != null && !planId.equals(census.references.price(priceId).get("planId"))) { throw new ApiException(ErrorCode.VALIDATION_ERROR); }
        // Complete the previous leave before reactivation can make its delayed consumer obsolete.
        for (var dog : census.dogs.matching(org.springframework.data.mongodb.core.query.Criteria.where("memberId").is(id).and("status").ne("INACTIVE"))) {
            dogs.automaticDeactivation(dog.id, "MEMBER_LEFT");
        }
        var history = new ArrayList<>(member.leaveHistory == null ? List.<Map<String, Object>>of() : member.leaveHistory);
        history.add(object("leaveDate", member.leaveDate == null ? null : member.leaveDate.toString(), "leftAt", member.leftAt, "leftReason", member.leftReason, "reactivatedAt", clock.instant())); member.leaveHistory = List.copyOf(history);
        if (member.accountId == null && member.memberNumber != null && !"SIGNUP_REJECTED".equals(member.leftReason)) {
            member.accountId = createReactivationAccount(member);
        }
        member.leftAt = null; member.leftReason = null;
        if (census.enabled(Module.BILLING)) { member.planId = planId; member.priceId = priceId; member.nextInvoiceDate = nextInvoiceDate; }
        census.members.save(member); statuses.transition(id, "ACTIVE", today(), null);
    }
    private String createReactivationAccount(Member member) {
        var contacts = rows(member.contactEmails);
        if (contacts.isEmpty() || contacts.getFirst().get("email") == null || Boolean.TRUE.equals(contacts.getFirst().get("bounced"))) {
            throw invalid("contactEmails", "INVALID_EMAIL");
        }
        var primary = Map.of("email", contacts.getFirst().get("email"));
        String email = string(validation.emails(List.of(primary), List.of()).getFirst().get("email"));
        var shared = org.springframework.data.mongodb.core.query.Criteria.where("contactEmails.email")
                .regex(java.util.regex.Pattern.compile("^" + java.util.regex.Pattern.quote(email) + "$", java.util.regex.Pattern.CASE_INSENSITIVE))
                .and("_id").ne(member.id).and("erasedAt").is(null);
        if (!census.members.matching(shared).isEmpty() || migrationIdentities.preview(email) != null) {
            throw new ApiException(ErrorCode.EMAIL_EXISTS);
        }
        if (migrationIdentities.hasMembership(member.id)) { throw new ApiException(ErrorCode.MEMBER_NOT_ACTIVE); }
        return migrationIdentities.apply(member.id, email, CensusAuditLabels.fullName(member), census.config().club().defaultLocale(), true, Set.of("MEMBER"));
    }
    @Transactional
    @Audited(action = AuditAction.LEAVE_RESOLVED, entityType = "'Member'", entity = "#memberId", member = "#memberId")
    public LeaveRequest packExpired(String memberId, String packId) {
        if (!census.enabled(Module.PACKS)) { return null; }
        census.members.lock(); var member = census.members.findById(memberId).orElse(null); var pack = census.references.packById(packId);
        if (member == null || member.erasedAt != null || !"ACTIVE".equals(member.status) || member.leaveDate != null || pack.isEmpty()
                || !memberId.equals(pack.get("memberId")) || !"EXPIRED".equals(pack.get("state"))
                || !"PACK".equals(census.references.plan(member.planId).get("type")) || census.references.livePack(memberId, today())
                || requests.ofMember(memberId).stream().anyMatch(r -> packId.equals(r.packBalanceId()))) { return null; }
        var effective = LocalDate.parse(pack.get("expiresOn").toString()).plusDays(census.config().get("leave.packExpiryGraceDays", Integer.class));
        var e = draft(memberId, effective, "PACK_EXPIRED", LeaveSource.PACK_EXPIRED); e.packBalanceId = packId;
        approve(e, member, effective, null); var result = changed(requests.insert(e.snapshot()));
        emit("LeaveResolved", result, Map.of("decision", LifecycleDecision.APPROVED)); return result;
    }
    @Transactional
    @Audited(action = AuditAction.LEAVE_CANCELLED, entityType = "'Member'", entity = "#memberId", member = "#memberId")
    public void packOpened(String memberId) {
        if (!census.enabled(Module.PACKS)) { return; }
        census.members.lock(); var m = census.members.findById(memberId).orElse(null);
        if (m != null && "ACTIVE".equals(m.status) && m.leaveDate != null && m.leaveRequestId != null
                && get(m.leaveRequestId).source() == LeaveSource.PACK_EXPIRED && census.references.livePack(memberId, today())) { cancelPlanned(memberId, true); }
    }
    @Transactional
    public void closeForLeft(String memberId) {
        census.members.lock(); var m = census.members.findById(memberId).orElse(null);
        if (m == null || !"LEFT".equals(m.status)) { return; }
        closePeriods(memberId, m.leaveDate == null ? today() : m.leaveDate, true);
        for (var r : requests.ofMember(memberId)) { if (r.state() == LeaveRequestState.PENDING) { cancelRequest(r, LifecycleCanceller.SYSTEM, LeaveCancelReason.ADMIN); } }
    }
    private LeaveRequest changed(LeaveRequest saved) {
        dashboard.invalidateCountersAfterCommit(saved.clubId());
        return saved;
    }
    LeaveRequest save(LeaveEdit e, Long expected) { e.version = expected + 1; e.updatedAt = clock.instant(); return changed(requests.save(e.snapshot(), expected)); }
    void emit(String type, LeaveRequest r, Map<String, Object> extra) {
        var payload = object("requestId", r.id(), "memberId", r.memberId(), "origin", r.origin(), "source", r.source(), "requestedDate", r.requestedDate(),
                "reasonKey", r.reasonKey(), "effectiveDate", r.decision() == null ? null : r.decision().effectiveDate(), "cancelledBookings", r.cancelledBookings(),
                "admin_text", r.decision() == null ? null : r.decision().note()); payload.putAll(extra); events.emit(type, "LeaveRequest", r.id(), payload);
    }
}
