package com.agilityhub.core.payments.application;

import com.agilityhub.core.payments.persistence.*;
import com.agilityhub.core.clubs.catalogs.application.BillingCatalogAccess;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.platform.application.RequiresModule;
import com.agilityhub.core.shared.application.*;
import com.agilityhub.core.shared.domain.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiresModule(Module.BILLING)
public class ManualUpfrontPayments {
    private final UpfrontPaymentRepository payments; private final PackBalanceService packs; private final BillingCensusAccess census;
    private final BillingCatalogAccess catalog; private final PaymentAudits audit; private final BillingEvents events; private final Clock clock; private final ClubClock local;
    public ManualUpfrontPayments(UpfrontPaymentRepository payments, PackBalanceService packs, BillingCensusAccess census, BillingCatalogAccess catalog,
            PaymentAudits audit, BillingEvents events, Clock clock, ClubClock local) {
        this.payments = payments; this.packs = packs; this.census = census; this.catalog = catalog; this.audit = audit; this.events = events; this.clock = clock; this.local = local;
    }
    public List<Map<String,Object>> list(String memberId, String status) {
        return payments.member(memberId).stream().filter(p -> status == null || p.status().equals(status))
                .sorted(Comparator.comparing(UpfrontPayment::createdAt).reversed()).map(this::view).toList();
    }
    @Transactional
    public Map<String,Object> record(String memberId, String dogId, String concept, Money due, Money paid, String channel, LocalDate paidOn, String reference, String note) {
        var member = census.member(memberId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!due.currency().equals(paid.currency())) { throw new ApiException(ErrorCode.CURRENCY_MISMATCH); }
        if (due.amountMinor() < 0 || paid.amountMinor() < 0) { throw new ApiException(ErrorCode.VALIDATION_ERROR); }
        if (paid.amountMinor() > due.amountMinor()) { throw new ApiException(ErrorCode.AMOUNT_EXCEEDS_DUE); }
        if ("PACK".equals(concept)) {
            if (!packs.enabled()) { throw new ApiException(ErrorCode.MODULE_DISABLED); }
            catalog.pack(member.planId()); if (dogId == null) { throw BillingContractAccess.invalid("dogId"); }
        }
        String id = UUID.randomUUID().toString(); String packId = null;
        var at = paidOn.atStartOfDay(local.now(TenantContext.require()).getZone()).toInstant();
        if ("PACK".equals(concept) && paid.equals(due)) { packId = packs.open(memberId, dogId, member.planId(), id, paidOn, null, null, null).id(); }
        var payment = payments.insert(new UpfrontPayment(id, TenantContext.require(), memberId, dogId, concept, concept, due, paid,
                paid.equals(due) ? "PAID" : paid.amountMinor() == 0 ? "DUE" : "PARTIAL", "MANUAL", null, clock.instant(), at, null,
                null, null, null, packId, null, channel, reference, List.of(), note));
        events.publish(com.agilityhub.core.payments.domain.BillingEvent.Kind.UpfrontPaymentRecorded, id,
                Map.of("paymentId", id, "memberId", memberId, "concept", concept, "provider", "MANUAL", "amountPaid", paid));
        audit.recorded(id, memberId, paid); return view(payment);
    }
    @Transactional
    public Map<String,Object> adjust(String id, com.agilityhub.core.payments.domain.ManualPaymentAction action,
            Money expectedDue, Money expectedPaid, String expectedStatus, Money amount,
            com.agilityhub.core.payments.domain.ManualChannel channel, LocalDate paidOn, String reason) {
        payments.lock(id);
        var p = payments.findById(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        var member = census.member(p.memberId()).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if ("ERASED".equals(member.status())) { throw new ApiException(ErrorCode.MEMBER_ERASED); }
        if (!p.status().equals(expectedStatus) || !p.amountDue().equals(expectedDue) || !p.amountPaid().equals(expectedPaid)) {
            throw new ApiException(ErrorCode.STALE_VERSION);
        }
        if ((p.provider() != null && !"MANUAL".equals(p.provider())) || p.checkoutSessionId() != null || p.stripe() != null
                || p.bookingId() != null || p.activityRegistrationId() != null || p.dispute() != null
                || (p.refunds() != null && !p.refunds().isEmpty())
                || !(action == com.agilityhub.core.payments.domain.ManualPaymentAction.REVERSE
                    ? "PAID".equals(p.status()) || "PARTIAL".equals(p.status()) : Set.of("DUE","PARTIAL").contains(p.status()))) {
            throw new ApiException(ErrorCode.INVALID_STATE);
        }
        Money due = p.amountDue(), paid = p.amountPaid();
        String status, packId = p.packBalanceId(), method = p.channel();
        var at = p.paidAt();
        switch (action) {
            case SETTLE -> {
                if (amount == null || amount.amountMinor() <= 0 || channel == null || paidOn == null
                        || paidOn.isAfter(local.today(TenantContext.require()))) { throw BillingContractAccess.invalid("amount"); }
                paid = paid.plus(amount);
                at = paidOn.atStartOfDay(local.now(TenantContext.require()).getZone()).toInstant();
                method = channel.name();
            }
            case CHANGE_DUE -> {
                if (amount == null || !due.currency().equals(amount.currency()) || amount.amountMinor() <= 0) { throw BillingContractAccess.invalid("amount"); }
                due = amount;
            }
            case CANCEL -> {
                // Keep money already received when the club waives the outstanding balance.
                if (paid.amountMinor() > 0) { due = paid; }
            }
            case REVERSE -> {
                if (packId != null) { packs.reverseUnconsumed(packId, reason); }
                paid = new Money(0, due.currency());
                at = null;
            }
        }
        if (paid.amountMinor() > due.amountMinor()) { throw new ApiException(ErrorCode.AMOUNT_EXCEEDS_DUE); }
        if (action == com.agilityhub.core.payments.domain.ManualPaymentAction.REVERSE ||
                (action == com.agilityhub.core.payments.domain.ManualPaymentAction.CANCEL && paid.amountMinor() == 0)) { status = "CANCELLED"; }
        else { status = paid.equals(due) ? "PAID" : paid.amountMinor() == 0 ? "DUE" : "PARTIAL"; }
        if ("PACK".equals(p.concept()) && "PAID".equals(status) && packId == null) {
            var plan = census.packPlan(p.memberId(), p.dogId());
            packId = packs.open(p.memberId(), p.dogId(), plan, id, paidOn == null ? local.today(TenantContext.require()) : paidOn, null, null, null).id();
        }
        payments.adjust(id, due, paid, status, method, at, packId);
        audit.adjusted(id, p.memberId(), reason, Map.of("operation", action.name(), "previousDue", p.amountDue(), "previousPaid", p.amountPaid(),
                "previousStatus", p.status(), "amountDue", due, "amountPaid", paid, "status", status, "paidOn", Objects.toString(paidOn,""),
                "channel", Objects.toString(method,"")));
        return view(payments.findById(id).orElseThrow());
    }
    private Map<String,Object> view(UpfrontPayment p) {
        var out = new LinkedHashMap<String,Object>();
        out.put("id", p.id()); out.put("memberId", p.memberId()); out.put("dogId", p.dogId()); out.put("concept", p.concept()); out.put("signupConcept", p.signupConcept());
        out.put("amountDue", p.amountDue()); out.put("amountPaid", p.amountPaid()); out.put("status", p.status());
        var provider = new LinkedHashMap<String,Object>(); provider.put("type", p.provider()); provider.put("channel", p.channel()); provider.put("paidAt", p.paidAt()); provider.put("reference", p.reference());
        provider.put("checkoutSessionId", p.checkoutSessionId()); provider.put("paymentIntentId", p.stripe() == null ? null : p.stripe().paymentIntentId()); provider.put("chargeId", p.stripe() == null ? null : p.stripe().chargeId());
        out.put("provider", p.provider() == null ? null : provider); out.put("bookingId", p.bookingId()); out.put("activityRegistrationId", p.activityRegistrationId());
        out.put("packBalanceId", p.packBalanceId()); out.put("refunds", p.refunds() == null ? List.of() : p.refunds()); out.put("note", p.note()); out.put("createdAt", p.createdAt()); out.put("paidAt", p.paidAt());
        out.put("dispute", p.dispute()); return out; // PAY-06: the Stripe dispute (chargeback) flag
    }
}
