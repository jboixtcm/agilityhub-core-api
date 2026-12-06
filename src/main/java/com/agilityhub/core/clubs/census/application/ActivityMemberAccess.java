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
    public record LeagueEntry(String dog, String handler) { }
    public record Participant(String memberId, String dogId) { }
    public List<LeagueEntry> leagueEntries(List<Participant> participants) {
        if (participants.isEmpty()) { return List.of(); }
        var legacyMembers = participants.stream().filter(p -> p.dogId() == null).map(Participant::memberId).toList();
        var dogIds = participants.stream().map(Participant::dogId).filter(Objects::nonNull).toList();
        var dogs = access.dogs.matching(new Criteria().orOperator(Criteria.where("memberId").in(legacyMembers).and("status").is("ACTIVE"),
                Criteria.where("_id").in(dogIds)));
        var names = new HashMap<String, String>();
        var memberIds = participants.stream().map(Participant::memberId).distinct().toList();
        for (var member : access.members.matching(Criteria.where("_id").in(memberIds).and("erasedAt").is(null))) {
            names.put(member.id, CensusAuditLabels.fullName(member));
        }
        var entries = new ArrayList<LeagueEntry>();
        for (var participant : participants) {
            if (!names.containsKey(participant.memberId())) { continue; }
            for (var dog : dogs) {
                boolean included = participant.dogId() == null
                        ? participant.memberId().equals(dog.memberId) && "ACTIVE".equals(dog.status)
                        : participant.dogId().equals(dog.id);
                if (included) {
                    entries.add(new LeagueEntry(dog.name, dog.handlerName == null || dog.handlerName.isBlank()
                            ? Objects.toString(names.get(participant.memberId()), "") : dog.handlerName));
                }
            }
        }
        entries.sort(Comparator.comparing(LeagueEntry::dog, String.CASE_INSENSITIVE_ORDER).thenComparing(LeagueEntry::handler));
        return entries;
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
