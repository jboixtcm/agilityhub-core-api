package com.agilityhub.core.clubs.bookings.application;

import com.agilityhub.core.clubs.bookings.application.ports.*;
import com.agilityhub.core.clubs.bookings.domain.*;
import com.agilityhub.core.clubs.bookings.persistence.*;
import com.agilityhub.core.clubs.census.application.BookingMemberAccess;
import com.agilityhub.core.clubs.scheduling.application.ClassSessionBookingAccess;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.shared.application.CacheLoads;
import com.agilityhub.core.shared.application.LocaleContext;
import com.agilityhub.core.shared.domain.*;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

/**
 * S08 screen 04, `GET /me/bookable-classes?dogId=` (WP-08-D). Exactly one dog: the requested one, else
 * `Member.lastDogForClass` while still accessible, else the first own dog (R-08-23). The classes are the ACTIVE ones with
 * `startsAt > now` up to the end of W2 (R-08-04) admitted for the dog's level, minus those the dog has booked or waits for,
 * each with the server-decided R-08-03 state through {@link BookableRow} over {@link BookingEligibility},
 * {@link BookingLimits} (via {@link BookingChecks#limit}) and the class counters.
 * <p>The class list and its counters come from {@link BookableClassesCache} (S15 R-15-11: owned by S08, key
 * `{clubId}:{W0 key}`, TTL 30 s, warmed by P1); the per-dog part (exclusions, limits, pack, block, inactivity, leave) is
 * always read live, and so are the open FIFO offers that keep a seat for another dog (R-08-14, INC-40). Class labels are
 * cached for the same 30 s per class version and locale.
 */
@Service
public class BookableClassesQuery {
    private final BookingContext context; private final BookingMemberAccess census; private final MemberDogs dogs; private final BookableClassesCache base;
    private final BookingChecks checks; private final BookingRepository bookings; private final WaitlistEntryRepository waitlist;
    private final BookingViews views; private final PackBalancePort packs; private final InactivityPort inactivity;
    private final SingleClassChargePort charges; private final MemberActivityRowsPort activities;
    private final CacheLoads<String, ClassSessionBookingAccess.Labels> labels;
    private final CacheLoads<String, ClassSessionBookingAccess.Labels> openingLabels;
    public BookableClassesQuery(BookingContext context, BookingMemberAccess census, MemberDogs dogs, BookableClassesCache base, BookingChecks checks,
            BookingRepository bookings, WaitlistEntryRepository waitlist, BookingViews views, PackBalancePort packs,
            InactivityPort inactivity, SingleClassChargePort charges, MemberActivityRowsPort activities, Clock clock) {
        this.context = context; this.census = census; this.dogs = dogs; this.base = base; this.checks = checks; this.bookings = bookings; this.waitlist = waitlist;
        this.views = views; this.packs = packs; this.inactivity = inactivity; this.charges = charges; this.activities = activities;
        this.openingLabels = CacheLoads.of(Caffeine.newBuilder().maximumSize(5000).expireAfterWrite(Duration.ofMinutes(1))
                .ticker(() -> TimeUnit.MILLISECONDS.toNanos(clock.millis())).build());
        this.labels = CacheLoads.of(Caffeine.newBuilder().maximumSize(5000).expireAfterWrite(BookableClassesCache.TTL)
                .ticker(() -> TimeUnit.MILLISECONDS.toNanos(clock.millis())).build());
    }

    /** Prepare only descriptions. Capacity, bookings and each dog's eligibility are still read at opening. */
    public void prepareOpening(Instant now) {
        var weeks = context.weeks();
        Instant opening = weeks.week(now).end();
        if (opening.isAfter(now.plusSeconds(30))) { return; }
        var sessions = base.sessionsForWeek(opening);
        var ids = sessions.stream().map(ClassSessionBookingAccess.Session::id).toList();
        for (var language : context.config().club().locales()) {
            var locale = Locale.forLanguageTag(language);
            try (var scope = LocaleContext.open(locale)) {
                var values = views.classLabels(ids);
                for (var session : sessions) {
                    var value = values.get(session.id());
                    if (value != null) { openingLabels.get(labelKey(session, locale), ignored -> value); }
                }
            }
        }
    }

    private String labelKey(ClassSessionBookingAccess.Session session, Locale locale) {
        return context.clubId() + ":" + session.id() + ":" + session.version() + ":" + locale.toLanguageTag();
    }

    public Map<String, Object> bookable(String memberId, String dogId) {
        var member = census.member(memberId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        var chips = dogs.chips(memberId);
        var chip = select(chips, dogId, member.lastDogForClass());
        var dog = chip.dog();
        var owner = member.id().equals(dog.memberId()) ? member
                : census.member(dog.memberId()).orElseThrow(() -> new ApiException(ErrorCode.DOG_NOT_ACCESSIBLE));
        var now = context.now(); var zone = context.zone(); var today = now.atZone(zone).toLocalDate();
        var out = new LinkedHashMap<String, Object>();
        out.put("dog", BookingViews.map("id", dog.id(), "name", dog.name(), "sex", dog.sex(), "levelId", dog.levelId(), "levelName", chip.levelName(), "own", chip.own()));
        out.put("dogs", chips.stream().map(MemberDogs.Chip::home).toList());
        var pack = context.enabled(Module.PACKS) ? packs.balance(owner.id(), dog.id()) : Optional.<PackBalancePort.Balance>empty();
        out.put("pack", pack.map(p -> BookingViews.map("planName", census.planName(owner.id(), LocaleContext.current()), "sessionsTotal", p.total(),
                "consumed", p.consumed(), "available", p.available(), "expiresOn", p.expiresOn(), "state", PackCard.state(p.available(), p.expiresOn(), today,
                        context.integer("billing.packLowBalanceSessions"), context.integer("billing.packExpiryWarningDays")))).orElse(null));
        var terms = context.enabled(Module.SINGLE_CLASS) ? charges.terms(owner.id()) : Optional.<SingleClassChargePort.Terms>empty();
        out.put("singleClass", terms.map(t -> BookingViews.map("chargeMode", t.mode(), "pricePerClass", t.price())).orElse(null));
        var blocked = member.blocked() ? member : owner.blocked() ? owner : null;
        out.put("bookingBlock", blocked == null ? null : Map.of("reason", Objects.toString(blocked.blockReason(), "")));
        // S08 §9: with ACTIVITIES off screen 04 has no «Activitats» block at all, so it is absent like `pack` and `singleClass`.
        out.put("activities", com.agilityhub.core.shared.application.CurrentUser.bookingsOnly() || !context.enabled(Module.ACTIVITIES) ? null : activities.bookable(memberId, dog.id()).stream()
                .map(a -> BookingViews.map("id", a.id(), "title", a.title(), "startsAtLocal", a.startsAtLocal(), "freeSeats", a.freeSeats(),
                        "registrationId", a.registrationId(), "rowState", a.rowState(), "startTime", a.startTime(), "endTime", a.endTime(), "waiting", a.waiting())).toList());
        var entries = waitlist.liveForDogs(List.of(dog.id()), now);
        out.put("classes", classes(dog, owner, blocked != null, pack, terms, now, entries));
        if (context.enabled(Module.WAITLIST)) {
            var visibleEntries = entries.stream().filter(entry -> owner.id().equals(entry.memberId())).toList();
            var waitingLabels = views.classLabels(visibleEntries.stream().map(WaitlistEntry::classSessionId).toList());
            out.put("waitlistedClasses", visibleEntries.stream().map(entry -> {
                var label = waitingLabels.get(entry.classSessionId());
                return BookingViews.map("id", entry.classSessionId(), "waitlistEntryId", entry.id(), "startsAtLocal", views.local(entry.classStartsAt()),
                        "description", label == null ? "" : label.description(), "ringColor", label == null ? null : label.ringColor());
            }).toList());
        }
        return out;
    }

    private static MemberDogs.Chip select(List<MemberDogs.Chip> chips, String dogId, String lastDogForClass) {
        if (dogId != null) { return chips.stream().filter(c -> c.id().equals(dogId)).findFirst().orElseThrow(() -> new ApiException(ErrorCode.DOG_NOT_ACCESSIBLE)); }
        return chips.stream().filter(c -> c.id().equals(lastDogForClass)).findFirst()
                .or(() -> chips.stream().filter(MemberDogs.Chip::own).findFirst()).or(() -> chips.stream().findFirst())
                .orElseThrow(() -> new ApiException(ErrorCode.DOG_NOT_ACCESSIBLE));
    }

    private List<Map<String, Object>> classes(BookingMemberAccess.Dog dog, BookingMemberAccess.Member owner, boolean blocked, Optional<PackBalancePort.Balance> pack,
            Optional<SingleClassChargePort.Terms> terms, Instant now, List<WaitlistEntry> entries) {
        var cached = base.get(); var weeks = context.weeks(); var zone = context.zone(); var locale = LocaleContext.current();
        var taken = new HashSet<String>();
        bookings.forDogs(List.of(dog.id()), BookingRepository.LIVE, now, cached.to()).forEach(b -> taken.add(b.classSessionId()));
        var lateCancellations = new HashSet<String>();
        bookings.forDogs(List.of(dog.id()), List.of(BookingState.CANCELLED_LATE), now, cached.to()).stream()
                .filter(b -> b.cancelReason() == BookingCancelReason.MEMBER && owner.id().equals(b.memberId()))
                .forEach(b -> lateCancellations.add(b.classSessionId()));
        var ownQueue = entries.stream()
                .collect(java.util.stream.Collectors.toMap(WaitlistEntry::classSessionId, e -> e));
        boolean levelsEnabled = context.flag("levels.enabled"), waitlistOn = context.enabled(Module.WAITLIST), inactivityOn = context.enabled(Module.INACTIVITY);
        int waitlistMax = context.integer("waitlist.maxPerClass");
        var limits = new HashMap<String, BookingLimits.Result>();
        // Audit PERF-01: the owner's inactivity and the dog's pack are read once per class date, not once per class.
        var inactiveOn = new HashMap<LocalDate, Boolean>(); var packOn = new HashMap<LocalDate, Optional<PackBalancePort.Balance>>();
        var user = com.agilityhub.core.shared.application.CurrentUser.current();
        boolean delegated = user != null && user.impersonation() != null && !user.impersonation().bookingsOnly();
        // R-08-14 (INC-40, E11-T10): read live, one query; a seat on an open FIFO offer of another dog is not free on 04.
        var offers = WaitlistTransitions.offeredDogs(context, waitlist, cached.classes().stream().map(ClassSessionBookingAccess.Session::id).toList(), now);
        var result = new ArrayList<Map<String, Object>>();
        var missing = cached.classes().stream().filter(s -> s.startsAt().isAfter(now) && !taken.contains(s.id())
                && BookingEligibility.levelAllowed(levelsEnabled, dog.levelId(), s.levelIds()))
                .filter(s -> openingLabels.getIfPresent(labelKey(s, locale)) == null && labels.getIfPresent(labelKey(s, locale)) == null)
                .map(ClassSessionBookingAccess.Session::id).toList();
        var batch = missing.isEmpty() ? Map.<String,ClassSessionBookingAccess.Labels>of() : views.classLabels(missing);
        for (var s : cached.classes()) {
            if (!s.startsAt().isAfter(now) || taken.contains(s.id()) || !BookingEligibility.levelAllowed(levelsEnabled, dog.levelId(), s.levelIds())) { continue; }
            var week = weeks.week(s.startsAt()); var relative = weeks.relative(s.startsAt(), now); var date = s.startsAt().atZone(zone).toLocalDate();
            BookableRow.NotBookable reason = blocked ? BookableRow.NotBookable.BLOCKED
                    : inactivityOn && inactiveOn.computeIfAbsent(date, day -> inactivity.covering(owner.id(), day).isPresent()) ? BookableRow.NotBookable.INACTIVITY
                    : BookingEligibility.leaving(owner.leaveDate(), s.startsAt(), zone) ? BookableRow.NotBookable.LEAVING : null;
            boolean reactivating = lateCancellations.contains(s.id());
            boolean limitDone = !reactivating && !delegated && relative != RelativeWeek.LATER
                    && limits.computeIfAbsent(week.key(), key -> checks.limit(key, relative, dog.id(), owner.id(), now)).done();
            var sessionPack = !reactivating && context.enabled(Module.PACKS) ? packOn.computeIfAbsent(date, day -> packs.balance(owner.id(), dog.id(), day))
                    : Optional.<PackBalancePort.Balance>empty();
            int occupied = s.booked() + WaitlistTransitions.others(offers.getOrDefault(s.id(), Set.of()), dog.id()).size();
            var ownEntry = ownQueue.get(s.id());
            if (ownEntry != null) {
                // Normally the dog's live entry is managed in its agenda. A public vacancy after a FIFO turn
                // must also be visible here to someone whose old turn or later queue entry is still on record.
                boolean publicSeat = waitlistOn && context.waitlistMode() == WaitlistMode.FIFO && occupied < s.capacity()
                        && !offers.getOrDefault(s.id(), Set.of()).contains(dog.id())
                        && (ownEntry.state() == WaitlistState.ACTIVE || ownEntry.confirmBy() != null && !ownEntry.confirmBy().isAfter(now));
                if (!publicSeat) { continue; }
            }
            var row = BookableRow.resolve(new BookableRow.Input(reason, relative == RelativeWeek.LATER,
                    sessionPack.isPresent() && BookingEligibility.packEmpty(new BookingEligibility.Pack(sessionPack.get().available(), sessionPack.get().expiresOn()), date),
                    limitDone, occupied >= s.capacity(), waitlistOn, s.waiting(), waitlistMax));
            String key = labelKey(s, locale);
            var label = openingLabels.getIfPresent(key);
            if (label == null) { label = labels.get(key, ignored -> batch.containsKey(s.id()) ? batch.get(s.id()) : views.labels(s)); }
            var out = new LinkedHashMap<String, Object>();
            out.put("id", s.id()); out.put("startsAtLocal", views.local(s.startsAt())); out.put("endsAtLocal", views.local(s.endsAt()));
            out.put("description", label.description()); out.put("ringName", label.ringName()); out.put("ringColor", label.ringColor());
            out.put("week", relative); out.put("state", row.state()); out.put("notBookableReason", row.reason());
            out.put("freeSeats", Math.max(0, s.capacity() - occupied));
            out.put("waiting", waitlistOn ? s.waiting() : null); out.put("waitlistMax", waitlistOn ? waitlistMax : null);
            out.put("opensAt", row.state() == BookableRow.State.NOT_YET_OPEN ? weeks.opensAt(week) : null);
            out.put("price", reactivating ? null : terms.map(SingleClassChargePort.Terms::price).orElse(null));
            result.add(out);
        }
        return result;
    }
}
