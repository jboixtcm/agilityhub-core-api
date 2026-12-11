package com.agilityhub.core.clubs.activities.application;

import com.agilityhub.core.clubs.activities.persistence.*;
import com.agilityhub.core.clubs.activities.domain.*;
import com.agilityhub.core.clubs.census.application.ActivityMemberAccess.Dog;
import com.agilityhub.core.clubs.scheduling.application.ports.ActivityTitlePort;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.shared.application.*;
import com.agilityhub.core.shared.domain.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import static com.agilityhub.core.clubs.activities.application.ActivityProjection.object;

@Service
public class ActivityQueryService implements ActivityTitlePort {
    private final ActivityRepository activities; private final ActivityRegistrationRepository registrations;
    private final ActivityContext context; private final ActivityProjection projection; private final DogOwnerAccess dogs;
    public ActivityQueryService(ActivityRepository activities,ActivityRegistrationRepository registrations,ActivityContext context,ActivityProjection projection,DogOwnerAccess dogs) {
        this.activities=activities; this.registrations=registrations; this.context=context; this.projection=projection; this.dogs=dogs;
    }
    public List<Map<String,Object>> bookableFor(String memberId,String dogId) {
        if(!context.enabled(Module.ACTIVITIES)) return List.of();
        return bookableFor(memberId, dogId, registrations.forMember(memberId), true);
    }
    private List<Map<String,Object>> bookableFor(String memberId, String dogId, List<ActivityRegistration> memberRegistrations, boolean includeRegistrations) {
        var existing = new HashMap<String, ActivityRegistration>();
        for (var registration : memberRegistrations) {
            if (registration.state() != RegistrationState.CANCELLED && registration.matchesDog(dogId)) {
                existing.merge(registration.activityId(), registration, (a,b) -> a.dogId() != null ? a : b);
            }
        }
        var now = context.clock.instant();
        var open = activities.published().stream().filter(a -> {
            var registration = existing.get(a.id());
            if (registration == null || (registration.dogId() == null && dogId != null)) {
                return projection.open(a);
            }
            return includeRegistrations && context.times(a).endsAt().isAfter(now);
        }).toList();
        if (open.isEmpty()) { return List.of(); }
        var details = context.members.member(memberId);
        var member = context.eligibility(details, context.members.selectedDog(details, dogId));
        return open.stream().filter(a -> (existing.containsKey(a.id()) && (dogId == null || existing.get(a.id()).dogId() != null)) || ActivityEligibility.admitted(member.dogs(), a.levelIds(), context.levels(), dogId))
                .sorted(Comparator.comparing(a -> context.times(a).startsAt())).map(a -> row(a,member,dogId,existing.get(a.id()))).toList();
    }
    private Map<String,Object> row(Activity a,ActivityEligibility.Member member,String dogId, ActivityRegistration registration) {
        String state=projection.free(a)==null || projection.free(a)>0?"OPEN":projection.waitlist(a)?"FULL_WAITLIST":"FULL"; String reason=null;
        if (registration != null) {
            state = registration.state() == RegistrationState.WAITLISTED ? "WAITLISTED" : "REGISTERED";
            if (dogId != null && registration.dogId() == null) { state = "DOG_UNASSIGNED"; }
        } else {
            try { ActivityEligibility.check(a.state(),context.times(a),a.date(),member,a.levelIds(),context.levels(),context.enabled(Module.INACTIVITY),false,dogId,context.clock.instant()); }
            catch(ApiException error) { state="NOT_BOOKABLE"; reason=error.code().name(); }
        }
        return object("id",a.id(),"title",projection.title(a),"typeLabel",projection.type(a),"startsAtLocal",projection.local(context.times(a).startsAt()),
                "endsAtLocal",projection.endsAtLocal(a),"startTime",a.startTime(),"endTime",a.endTime(),"placeLabel",projection.place(a),"rowState",state,"notBookableReason",reason,
                "registrationId",registration == null || registration.dogId() == null ? null : registration.id(),
                "freeSeats",projection.free(a),"waiting",a.counters().waiting(),"waitlistEnabled",projection.waitlist(a));
    }
    public List<Map<String,Object>> liveRegistrationsFor(String memberId) {
        if(!context.enabled(Module.ACTIVITIES)) return List.of();
        var result=new ArrayList<Map<String,Object>>();
        for (var entry : upcoming(registrations.forMember(memberId)).entrySet()) {
            var r = entry.getKey();
            var a = entry.getValue();
            var times=context.times(a); result.add(object("type","ACTIVITY","id",r.id(),"activityId",a.id(),"state",r.state()==RegistrationState.ACTIVE?"REGISTERED":"WAITLISTED",
                    "title",projection.title(a),"startsAt",times.startsAt(),"startsAtLocal",projection.local(times.startsAt()),"endsAtLocal",projection.endsAtLocal(a),"ringName",projection.place(a),"dogId",r.dogId()));
        }
        result.sort(Comparator.comparing(r -> r.get("startsAtLocal").toString())); return result;
    }
    public List<Map<String,Object>> historyRowsFor(String memberId,Instant from,Instant to) {
        if(!context.enabled(Module.ACTIVITIES)) return List.of();
        var result=new ArrayList<Map<String,Object>>();
        Instant limit=context.clock.instant().atZone(context.zone()).minusMonths(context.config().get("history.monthsVisible",Integer.class)).toInstant();
        if(from.isBefore(limit)) from=limit;
        for(var r:registrations.forMember(memberId)) {
            var a=activities.require(r.activityId()); var start=context.times(a).startsAt();
            if(start.isBefore(from) || start.isAfter(to)) continue;
            String state=ActivityRows.historyState(r.state(),r.cancelReason(),a.state()); if(state==null) continue;
            result.add(object("type","ACTIVITY","id",r.id(),"activityId",a.id(),"memberPage",a.state().memberPage(),"title",projection.title(a),"state",state,"startsAt",start,
                    "startsAtLocal",projection.local(start),"ringName",projection.place(a),"dogId",r.dogId(),
                    "adminText",r.cancelReason()==RegistrationCancelReason.ACTIVITY_CANCELLED?a.cancellation().adminText():null));
        }
        return result;
    }
    @Override public Map<String,String> titles(Collection<String> ids,Locale locale) {
        if(!context.enabled(Module.ACTIVITIES)) return Map.of();
        try(var language=LocaleContext.open(locale)) {
            var result=new LinkedHashMap<String,String>(); activities.byIds(ids).forEach(a -> result.put(a.id(),projection.title(a))); return result;
        }
    }
    private Map<ActivityRegistration, Activity> upcoming(List<ActivityRegistration> registrations) {
        var live = registrations.stream().filter(r -> r.state() != RegistrationState.CANCELLED).toList();
        var byId = new HashMap<String, Activity>();
        activities.byIds(live.stream().map(ActivityRegistration::activityId).distinct().toList()).forEach(a -> byId.put(a.id(), a));
        var result = new LinkedHashMap<ActivityRegistration, Activity>();
        var now = context.clock.instant();
        for (var registration : live) {
            var activity = byId.get(registration.activityId());
            if (activity == null) { throw new ApiException(ErrorCode.NOT_FOUND); }
            if (context.times(activity).endsAt().isAfter(now)) { result.put(registration, activity); }
        }
        return result;
    }
    public Map<String,Object> mine(String dogId) {
        context.require(); String memberId=context.members.me();
        if(dogId!=null) try { dogs.requireDog(dogId,true,false); } catch(ApiException denied) { throw new ApiException(ErrorCode.DOG_NOT_ACCESSIBLE); }
        var memberRegistrations = registrations.forMember(memberId);
        var live = upcoming(memberRegistrations.stream().filter(r -> dogId == null || dogId.equals(r.dogId())).toList());
        // R-07-08 (E5-T22, review E5-T20 #5): the waiting ranks of every listed activity in one read, not one read per waiting row.
        var ranks=projection.waitlistRanks(live.keySet().stream().filter(r -> r.state()==RegistrationState.WAITLISTED).map(ActivityRegistration::activityId).toList());
        var mine=new ArrayList<Map<String,Object>>();
        live.forEach((r,a) -> {
            var row=new LinkedHashMap<>(projection.registration(r,a,ranks.getOrDefault(a.id(),Map.of()))); row.remove("memberId"); row.remove("registeredBy"); row.remove("impersonation"); mine.add(row);
        });
        return object("bookable",bookableFor(memberId,dogId,memberRegistrations,false),"mine",mine);
    }
    public Map<String,Object> detail(String id, String dogId, String registrationId) {
        context.require(); var a=activities.require(id);
        if(!a.state().memberPage()) throw new ApiException(ErrorCode.NOT_FOUND);
        String memberId=context.members.me(); var result=new LinkedHashMap<>(projection.activity(a,false));
        // The member view is a strict subset of the staff projection.
        result.keySet().retainAll(Set.of("id","slug","state","type","typeDisplay","title","shortDescription","longDescriptionHtml","image","documents","location","rings","allRings","date","startTime","endTime","startsAt","endsAt","registrationFrom","registrationTo","registrationOpen","minPlaces","maxPlaces","levelNames","waitlistEnabled","freeSeats"));
        var own = registrations.forMember(memberId).stream()
                .filter(r -> r.activityId().equals(id) && r.state() != RegistrationState.CANCELLED).toList();
        var matches = own.stream().filter(r -> (dogId == null || dogId.equals(r.dogId()))
                && (registrationId == null || registrationId.equals(r.id()))).toList();
        if (registrationId != null && matches.isEmpty()) { throw new ApiException(ErrorCode.NOT_FOUND); }
        var registration = matches.size() == 1 ? matches.getFirst() : null;
        var member = context.members.member(memberId);
        var activeDogs = dogId == null ? context.members.accessibleActiveDogs(member) : List.<Dog>of();
        var selected = context.members.selectedDog(member, dogId);
        if (dogId == null && activeDogs.size() == 1 && (registration == null || registration.dogId() == null)) {
            selected = activeDogs.getFirst();
        }
        var eligible = context.eligibility(member, selected);
        String selectedId = selected == null ? dogId : selected.id();
        var legacy = own.stream().filter(r -> r.dogId() == null).toList();
        String state = (String) row(a, eligible, selectedId, null).get("rowState");
        boolean assignable = selected != null && legacy.size() == 1 && !"NOT_BOOKABLE".equals(state)
                && (registration == null || registration.dogId() == null);
        result.put("assignableRegistrationId", assignable ? legacy.getFirst().id() : null);
        result.put("selectedDogId", selectedId);
        result.put("selectedDogName", selected == null ? registration == null ? null : registration.dogName() : selected.name());
        result.put("chooseDog", dogId == null && (matches.size() > 1 || ((registration == null || registration.dogId() == null) && activeDogs.size() > 1)));
        result.put("myRegistration",registration==null?null:projection.registration(registration,a));
        result.put("rowState", state);
        result.put("cancellableUntil",CancellationDeadline.deadline(context.deadlinePolicy(),registration==null?RegistrationState.ACTIVE:registration.state(),context.times(a),context.impersonated())); return result;
    }
}
