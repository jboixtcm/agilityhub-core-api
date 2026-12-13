package com.agilityhub.core.clubs.scheduling.application;

import com.agilityhub.core.clubs.scheduling.domain.*;
import com.agilityhub.core.clubs.scheduling.persistence.*;
import com.agilityhub.core.clubs.scheduling.application.ports.*;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.shared.application.*;
import com.agilityhub.core.shared.domain.*;
import java.time.*;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class ClassSessionService {
    private final ClassSessionRepository classes; private final WeekRepository weeks; private final RingBlockRepository blocks;
    private final PlanningContext context; private final SchedulingTransactions transactions; private final SchedulingEvents events;
    private final SchedulingAudit audit; private final TrainingConflictPort training; private final Clock clock; private final ClassPlacements placements;
    public ClassSessionService(ClassSessionRepository classes, WeekRepository weeks, RingBlockRepository blocks, PlanningContext context,
            SchedulingTransactions transactions, SchedulingEvents events, SchedulingAudit audit, TrainingConflictPort training, Clock clock,
            ClassPlacements placements) {
        this.classes = classes; this.weeks = weeks; this.blocks = blocks; this.context = context; this.transactions = transactions;
        this.events = events; this.audit = audit; this.training = training; this.clock = clock; this.placements = placements;
    }
    public ClassSession require(String id) { return classes.findById(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND)); }
    /** Whether the week still has DRAFT classes (validation answers NOTHING_TO_VALIDATE otherwise). */
    public boolean hasDrafts(String weekId) {
        return classes.forWeek(weekId).stream().anyMatch(c -> c.state() == com.agilityhub.core.clubs.scheduling.domain.ClassState.DRAFT);
    }
    /** @param manualCapacity whether `capacity` was set by hand (MANUAL) rather than derived from the levels (AUTO) */
    public record Slot(String id, LocalDate date, String startTime, List<String> levelIds, int capacity, String state, boolean manualCapacity) { }
    /** The DRAFT or ACTIVE class of a ring at a club-local date and start time. */
    public Optional<Slot> slot(LocalDate date, String startTime, String ringId) {
        return classes.findLive(date, startTime, ringId).map(c -> new Slot(c.id(), c.date(), c.startTime(), c.levelIds(), c.capacity(), c.state().name(),
                c.capacityMode() == com.agilityhub.core.clubs.scheduling.domain.CapacityMode.MANUAL));
    }
    @PreAuthorize("hasRole('ADMIN')")
    public ClassSession create(LocalDate date, String start, String end, String ring, List<String> levels, List<String> instructors,
            Integer capacity, String description, boolean cancelBookings) {
        return create(date, start, end, ring, levels, instructors, capacity, description, cancelBookings, null);
    }
    /** With the placement the class plans (S16 R-16-13, {@link ClassPlacements}). */
    @PreAuthorize("hasRole('ADMIN')")
    public ClassSession create(LocalDate date, String start, String end, String ring, List<String> levels, List<String> instructors,
            Integer capacity, String description, boolean cancelBookings, String placementId) {
        return transactions.write(() -> {
            placements.check(placementId, ring);
            var now = clock.instant(); var actor = events.actor(); var monday = WeekCalendarRules.monday(date);
            var week = weeks.forStart(monday).orElseGet(() -> weeks.getOrCreate(new Week(UUID.randomUUID().toString(), TenantContext.require(),
                    WeekCalendarRules.isoYear(monday), WeekCalendarRules.isoWeek(monday), monday, monday.plusDays(6), WeekState.PENDING,
                    null, null, null, null, null, null, 0L, now, actor, now, actor)));
            var draft = new ClassSession(UUID.randomUUID().toString(), TenantContext.require(), week.id(), date, start, end, null, null, ring, levels, instructors,
                    capacity == null ? 0 : capacity, capacity == null ? CapacityMode.AUTO : CapacityMode.MANUAL, description,
                    week.state() == WeekState.VALIDATED ? ClassState.ACTIVE : ClassState.DRAFT, new ClassSession.Counters(0, 0),
                    new ClassSession.Risk(false, List.of(), null, null), null, null, null, null, -1L, now, actor, now, actor);
            var edit = new SessionEdit(draft); edit.placementId = placementId; validate(edit, cancelBookings, true, TemplateClassRules.Kept.NONE);
            // T-06-23 (A4-01): never a DRAFT class in a VALIDATED week. A DRAFT writes its week, so a concurrent validation conflicts.
            if (week.state() != WeekState.VALIDATED) { weeks.touch(week); }
            var saved = classes.insert(edit.snapshot(now, actor));
            events.publish(SchedulingEvent.Kind.ClassSessionCreated, saved.id(), Map.of("classId", saved.id())); return saved;
        });
    }
    @PreAuthorize("hasRole('ADMIN')")
    @SuppressWarnings("unchecked")
    public ClassSession patch(String id, long version, Map<String, Object> patch, boolean cancelBookings) {
        return transactions.write(() -> {
            var before = require(id); if (before.version() != version) { throw new ApiException(ErrorCode.STALE_VERSION); }
            ClassSessionRules.editable(before.state(), patch.keySet()); var edit = new SessionEdit(before);
            if (patch.containsKey("ringId")) { edit.ringId = (String) patch.get("ringId"); }
            if (patch.containsKey("levelIds")) { edit.levels = (List<String>) patch.get("levelIds"); }
            if (patch.containsKey("instructorIds")) { edit.instructors = (List<String>) patch.get("instructorIds"); }
            if (patch.containsKey("capacity")) { var cap = (Integer) patch.get("capacity"); edit.capacityMode = cap == null ? CapacityMode.AUTO : CapacityMode.MANUAL; edit.capacity = cap == null ? 0 : cap; }
            if (patch.containsKey("startTime")) { edit.startTime = (String) patch.get("startTime"); }
            if (patch.containsKey("endTime")) { edit.endTime = (String) patch.get("endTime"); }
            if (patch.containsKey("description")) { edit.description = (String) patch.get("description"); }
            if (patch.containsKey("notes")) { edit.notes = (String) patch.get("notes"); }
            if (patch.containsKey("riskExempt")) { requireActive(before); edit.risk = risk(before, (Boolean) patch.get("riskExempt")); }
            boolean moved = !patch.containsKey("placementId") && !Objects.equals(before.ringId(), edit.ringId);
            if (patch.containsKey("placementId")) { edit.placementId = (String) patch.get("placementId"); } else if (moved) { edit.placementId = placements.kept(edit.placementId); }
            // A new placement, or a new ring for the planned one, must still be a placement of the class's ring.
            if (patch.containsKey("placementId") || moved) { placements.check(edit.placementId, edit.ringId); }
            if (before.state() == ClassState.FINISHED && patch.containsKey("instructorIds")) {
                // A historical correction must not recalculate times or capacity using today's settings.
                TemplateClassRules.validateInstructors(edit.instructors, context.config().get("classes.maxInstructorsPerClass", Integer.class),
                        context.catalog(), before.instructorIds());
            } else if (!Set.of("notes", "placementId").containsAll(patch.keySet())) {
                validate(edit, cancelBookings, !Objects.equals(before.ringId(), edit.ringId) || !before.startTime().equals(edit.startTime) || !before.endTime().equals(edit.endTime),
                        new TemplateClassRules.Kept(before.instructorIds(), before.ringId(), before.levelIds()));
            }
            var after = classes.update(edit.snapshot(clock.instant(), events.actor()), version);
            var diff = new LinkedHashMap<String, Object>();
            // INC-40 (E11-T10, R-06-09): the instructors are a set; a reorder is kept as sent but is no change (no diff, no N-08b).
            for (String key : patch.keySet()) { Object old = field(before, key), next = field(after, key); if (!same(key, old, next)) { var change = new LinkedHashMap<String, Object>(); change.put("before", old); change.put("after", next); diff.put(key, change); } }
            events.publish(SchedulingEvent.Kind.ClassSessionUpdated, id, Map.of("classId", id, "diff", diff, "bookedCount", before.counters().booked()));
            // E11-T17 (N3 of E11-T10's review): a pure reorder changes nothing, so it is not audited either.
            if ((before.counters().booked() > 0 && !diff.isEmpty()) || (before.state() == ClassState.FINISHED && diff.containsKey("instructorIds"))) { audit.updated(before, after); }
            if (before.risk().exempt() != after.risk().exempt()) { riskEvent(before, after); }
            return after;
        });
    }
    private static boolean same(String key, Object old, Object next) {
        return key.equals("instructorIds") ? new HashSet<>((List<?>) old).equals(new HashSet<>((List<?>) next)) : Objects.equals(old, next);
    }
    private Object field(ClassSession c, String key) {
        return switch (key) {
            case "ringId" -> c.ringId(); case "levelIds" -> c.levelIds(); case "instructorIds" -> c.instructorIds();
            case "capacity" -> c.capacityMode() == CapacityMode.AUTO ? null : c.capacity(); case "startTime" -> c.startTime();
            case "endTime" -> c.endTime(); case "description" -> c.description(); case "notes" -> c.notes(); case "riskExempt" -> c.risk().exempt();
            case "placementId" -> c.placementId();
            default -> throw new ApiException(ErrorCode.VALIDATION_ERROR);
        };
    }
    @PreAuthorize("hasRole('ADMIN')")
    public ClassSession exemption(String id, boolean exempt) {
        return transactions.write(() -> {
            var before = require(id); requireActive(before); if (before.risk().exempt() == exempt) { return before; }
            var edit = new SessionEdit(before); edit.risk = risk(before, exempt);
            var after = classes.update(edit.snapshot(clock.instant(), events.actor()), before.version()); riskEvent(before, after); return after;
        });
    }
    private void riskEvent(ClassSession before, ClassSession after) {
        events.publish(SchedulingEvent.Kind.ClassRiskExemptionChanged, after.id(), Map.of("classId", after.id(), "exempt", after.risk().exempt())); audit.exempted(before, after);
    }
    private void requireActive(ClassSession c) { if (c.state() != ClassState.ACTIVE) { throw new ApiException(ErrorCode.INVALID_STATE); } }
    private ClassSession.Risk risk(ClassSession c, boolean exempt) { return new ClassSession.Risk(exempt, c.risk().notifiedBookingIds(), c.risk().adminNotifiedAt(), c.risk().lowAlertSentAt()); }
    private void validate(SessionEdit edit, boolean cancelBookings, boolean moving, TemplateClassRules.Kept kept) {
        var config = context.config(); var catalog = context.catalog();
        var start = WeekTemplateRules.time(edit.startTime); var end = WeekTemplateRules.time(edit.endTime);
        // Manual classes accept whole-minute times; the configured grid is a planning aid.
        ClassSessionRules.times(edit.before.date(), start, end, 1, context.opening(config));
        // INC-40 (E11-T10, S05 R-05-03): an edit keeps the class's own inactive references; a newly chosen one must be active.
        ClassSessionRules.references(edit.instructors, edit.ringId, edit.levels, edit.description, config.get("classes.maxInstructorsPerClass", Integer.class), config.get("levels.enabled", Boolean.class), catalog, kept);
        edit.capacity = context.capacity(edit.levels, edit.capacityMode, edit.capacity, catalog, config);
        if (edit.capacity < edit.counters.booked()) { throw new ApiException(ErrorCode.CAPACITY_BELOW_BOOKINGS); }
        var zone = ZoneId.of(config.club().timeZone());
        edit.startsAt = WeekCalendarRules.resolve(edit.before.date(), start, zone).instant(); edit.endsAt = WeekCalendarRules.resolve(edit.before.date(), end, zone).instant();
        if (moving && edit.ringId != null) { ringFree(edit.ringId, edit.startsAt, edit.endsAt, cancelBookings, config.modules()); }
    }
    /** A class placed on a ring (created, moved or restored): no ACTIVE block there, and live training bookings only with `cancelBookings`. */
    private void ringFree(String ringId, Instant startsAt, Instant endsAt, boolean cancelBookings, Set<Module> modules) {
        if (blocks.between(startsAt, endsAt).stream().anyMatch(b -> b.ringId().equals(ringId))) { throw new ApiException(ErrorCode.RING_BLOCKED); }
        // R-09-13: the ring-slot sequences a training booking of those slots also touches, so it conflicts in Mongo.
        if (modules.contains(Module.FREE_TRAINING)) { training.lockSlots(ringId, startsAt, endsAt); }
        var booked = modules.contains(Module.FREE_TRAINING) ? training.findActiveBookings(ringId, startsAt, endsAt) : List.<TrainingConflictPort.Booking>of();
        if (!booked.isEmpty()) {
            if (!cancelBookings) { throw new ApiException(ErrorCode.RING_HAS_BOOKINGS, Map.of("bookings", booked)); }
            training.cancelByClub(booked.stream().map(TrainingConflictPort.Booking::bookingId).toList(), "CLASS_SESSION");
        }
    }
    /**
     * SCH-01 (owner request, 12-11-2026): an ADMIN restores a CANCELLED class that has not started and was not deleted
     * ({@link ClassSessionRules#restorable}, else INVALID_STATE) to ACTIVE, with its cancellation cleared. What the cancellation
     * removed (bookings, waiting-list entries, holds) stays removed and nobody is notified: the class is bookable again with its
     * counters at {0, 0}. The ring must still be free, as for a new class: another DRAFT/ACTIVE class of the ring at that time →
     * CLASS_CONFLICT, an ACTIVE block → RING_BLOCKED, a live training booking → RING_HAS_BOOKINGS (never cancelled here). A class
     * without a ring has no ring to check. `ClassSessionUpdated{diff: state}` with `bookedCount` 0 (no N-08b) refreshes S09's
     * grid; the restoration is audited as CLASS_RESTORED.
     */
    @PreAuthorize("hasRole('ADMIN')")
    public ClassSession restore(String id) {
        return transactions.write(() -> {
            var before = require(id);
            ClassSessionRules.restorable(before.state(), before.cancellation() == null ? null : before.cancellation().reason(), before.startsAt(), clock.instant());
            if (before.ringId() != null) {
                boolean taken = classes.between(before.startsAt(), before.endsAt()).stream().anyMatch(c -> !c.id().equals(id)
                        && before.ringId().equals(c.ringId()) && (c.state() == ClassState.DRAFT || c.state() == ClassState.ACTIVE));
                if (taken) { throw new ApiException(ErrorCode.CLASS_CONFLICT); }
                ringFree(before.ringId(), before.startsAt(), before.endsAt(), false, context.config().modules());
            }
            var edit = new SessionEdit(before); edit.state = ClassState.ACTIVE; edit.cancellation = null;
            var after = classes.update(edit.snapshot(clock.instant(), events.actor()), before.version());
            events.publish(SchedulingEvent.Kind.ClassSessionUpdated, id, Map.of("classId", id,
                    "diff", Map.of("state", Map.of("before", before.state(), "after", after.state())), "bookedCount", 0));
            audit.restored(before, after); return after;
        });
    }
    /** `bin/core scheduling:finish-ended`: every class {@link #endedBy} {@code now}, finished in one transaction (the P8 job finishes one per item). */
    public int finishEnded(Instant now) {
        var cutoff = finishCutoff(now);
        return transactions.write(() -> {
            int count = 0;
            for (String id : endedBy(cutoff)) { if (finish(id, now, cutoff)) { count++; } }
            return count;
        });
    }
    /** S15 R-15-18b: a class ends for good `classes.finishGraceMinutes` after its `endsAt` (18:50–19:50 → the 20:05 tick). */
    public Instant finishCutoff(Instant now) { return now.minusSeconds(context.config().get("classes.finishGraceMinutes", Integer.class) * 60L); }
    /** Ids of the ACTIVE classes with `endsAt ≤ cutoff` (index `{clubId, state, endsAt}`), oldest end first; nothing written. */
    public List<String> endedBy(Instant cutoff) { return classes.findActiveEndedBy(cutoff).stream().map(ClassSession::id).toList(); }
    /**
     * ACTIVE → FINISHED with `finishedAt` (S06; terminal: afterwards only notes and instructors are editable), in the caller's transaction
     * when there is one. Idempotent by state: false for a class that is not ACTIVE any more or no longer ended by {@code cutoff}.
     * No business event (R-15-18).
     */
    public boolean finish(String id, Instant now, Instant cutoff) {
        return transactions.write(() -> {
            var before = classes.findById(id).orElse(null);
            if (before == null || before.state() != ClassState.ACTIVE || before.endsAt().isAfter(cutoff)) { return false; }
            var edit = new SessionEdit(before); edit.state = ClassState.FINISHED;
            classes.update(edit.snapshot(now, events.actor()), before.version()); classes.finishedAt(before.id(), now);
            return true;
        });
    }
}
