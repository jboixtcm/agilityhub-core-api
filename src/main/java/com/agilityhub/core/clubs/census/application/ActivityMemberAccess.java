package com.agilityhub.core.clubs.census.application;

import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.data.mongodb.core.query.Criteria;
import com.agilityhub.core.shared.application.CurrentUser;
import static com.agilityhub.core.clubs.census.application.CensusValues.*;

/** S07 reads census through this tenant-scoped application boundary. */
@Service
public class ActivityMemberAccess {
    public record Dog(String id, String status, String levelId, String name) { }
    public record Member(String id, String accountId, String name, String lastName, String number, String status, boolean membershipActive,
                         LocalDate leaveDate, Map<String,Object> bookingBlock, List<Dog> dogs, List<Map<String,Object>> inactivity,
                         List<Map<String,Object>> phones, List<String> emails) { }
    private final CensusAccess access;
    public ActivityMemberAccess(CensusAccess access) { this.access = access; }
    /** Called inside a booking transaction, before eligibility is read (S13 R-13-06/07). */
    public void lockBooking(String memberId) { access.members.lockBookingEligibility(memberId); }
    public Map<String,Object> notificationPreferences(String memberId) { return map(access.members.require(memberId).notificationPreferences); }
    public String me() { return access.me().id; }
    public List<String> activeIds() { return access.members.matching(Criteria.where("status").is("ACTIVE").and("erasedAt").is(null)).stream().map(m -> m.id).toList(); }
    public Map<String,Object> actorBlock() {
        var user = CurrentUser.current();
        if (user == null) return Map.of();
        String account = user.impersonation() == null ? user.accountId() : user.impersonation().actorAccountId();
        return access.members.matching(Criteria.where("accountId").is(account)).stream().findFirst().map(m -> map(m.bookingBlock)).orElse(Map.of());
    }
    public record LeagueEntry(String dog, String handler, String levelId) { }
    public record Participant(String memberId, String dogId, String dogName) { }
    public List<LeagueEntry> leagueEntries(List<Participant> participants) {
        if (participants.isEmpty()) { return List.of(); }
        var dogIds = participants.stream().map(Participant::dogId).filter(Objects::nonNull).toList();
        var byId = new HashMap<String, com.agilityhub.core.clubs.census.persistence.Dog>();
        access.dogs.matching(Criteria.where("_id").in(dogIds)).forEach(dog -> byId.put(dog.id, dog));
        var names = new HashMap<String, String>();
        var memberIds = participants.stream().map(Participant::memberId).distinct().toList();
        for (var member : access.members.matching(Criteria.where("_id").in(memberIds).and("erasedAt").is(null))) {
            names.put(member.id, CensusAuditLabels.fullName(member));
        }
        var entries = new ArrayList<LeagueEntry>();
        for (var participant : participants) {
            var dog = byId.get(participant.dogId());
            String name = dog == null ? participant.dogName() : dog.name;
            String handler = dog == null || dog.handlerName == null || dog.handlerName.isBlank()
                    ? names.getOrDefault(participant.memberId(), "") : dog.handlerName;
            entries.add(new LeagueEntry(name, handler, dog == null ? null : dog.levelId));
        }
        entries.sort(Comparator.comparing(LeagueEntry::dog, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                .thenComparing(LeagueEntry::handler));
        return entries;
    }
    public List<Dog> accessibleActiveDogs(Member member) {
        var reachable = access.reachableMemberIds(member.id());
        if (reachable.size() == 1 && reachable.contains(member.id())) {
            return member.dogs().stream().filter(d -> "ACTIVE".equals(d.status())).toList();
        }
        return access.dogs.matching(Criteria.where("memberId").in(reachable).and("status").is("ACTIVE"))
                .stream().map(d -> new Dog(d.id, d.status, d.levelId, d.name)).toList();
    }
    public Dog selectedDog(Member member, String dogId) {
        if (dogId == null) { return null; }
        for (var dog : member.dogs()) {
            if (dogId.equals(dog.id()) && "ACTIVE".equals(dog.status())) { return dog; }
        }
        var dog = access.dogs.findById(dogId).filter(d -> "ACTIVE".equals(d.status) && access.reachableMemberIds(member.id()).contains(d.memberId))
                .orElseThrow(() -> new com.agilityhub.core.shared.domain.ApiException(com.agilityhub.core.shared.domain.ErrorCode.DOG_NOT_ACCESSIBLE));
        return new Dog(dog.id, dog.status, dog.levelId, dog.name);
    }
    public Member member(String id) {
        var m = access.members.require(id);
        return new Member(m.id,m.accountId,java.util.stream.Stream.of(m.firstName,m.lastName1,m.lastName2).filter(Objects::nonNull).collect(java.util.stream.Collectors.joining(" ")),
                Objects.toString(m.lastName1, ""),Objects.toString(m.memberNumber, ""),m.status,
                "ACTIVE".equals(access.references.membership(id).get("status")),m.leaveDate,map(m.bookingBlock),
                access.dogs.matching(Criteria.where("memberId").is(id)).stream().map(d -> new Dog(d.id,d.status,d.levelId,d.name)).toList(),
                access.references.approvedInactivity(id),rows(m.phones),rows(m.contactEmails).stream().map(e -> string(e.get("email"))).filter(Objects::nonNull).toList());
    }
}
