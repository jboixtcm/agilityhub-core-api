package com.agilityhub.core.clubs.bookings.application;

import com.agilityhub.core.clubs.bookings.domain.BookableRow;
import com.agilityhub.core.clubs.bookings.domain.RelativeWeek;
import com.agilityhub.core.clubs.bookings.persistence.WaitlistEntryRepository;
import com.agilityhub.core.clubs.scheduling.application.ClassSessionBookingAccess;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.platform.application.PublicClubLocale;
import com.agilityhub.core.shared.domain.ApiException;
import com.agilityhub.core.shared.domain.ErrorCode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/** Anonymous projection of S08. Never return a session, a booking or a dog-specific eligibility decision. */
@Service
public class PublicClassSchedule {
    public record PublicClassRow(LocalDate date, String description, String startTime, String endTime,
            int freeSeats, String state, LocalDateTime opensAtLocal) { }
    public record PublicTimetable(String language, List<PublicClassRow> classes) { }

    private final BookingContext context;
    private final BookableClassesCache base;
    private final ClassSessionBookingAccess classes;
    private final WaitlistEntryRepository waitlist;

    public PublicClassSchedule(BookingContext context, BookableClassesCache base,
            ClassSessionBookingAccess classes, WaitlistEntryRepository waitlist) {
        this.context = context;
        this.base = base;
        this.classes = classes;
        this.waitlist = waitlist;
    }

    public PublicTimetable read(String language) {
        var config = context.config();
        if (!"ACTIVE".equals(config.club().status()) || config.get("bookings.publicScheduleOrigin", String.class).isBlank()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        var locale = PublicClubLocale.resolve(language, config);
        var now = context.now();
        var weeks = context.weeks();
        var sessions = base.get().classes().stream().filter(s -> s.startsAt().isAfter(now)).toList();
        var ids = sessions.stream().map(ClassSessionBookingAccess.Session::id).toList();
        var descriptions = classes.labels(ids, locale);
        var offers = WaitlistTransitions.offeredDogs(context, waitlist, ids, now);
        boolean waiting = context.enabled(Module.WAITLIST);
        int maximum = context.integer("waitlist.maxPerClass");
        var rows = sessions.stream().filter(s -> descriptions.containsKey(s.id())).map(s -> {
            int free = Math.max(0, s.capacity() - s.booked() - offers.getOrDefault(s.id(), Set.of()).size());
            var state = BookableRow.resolve(new BookableRow.Input(null,
                    weeks.relative(s.startsAt(), now) == RelativeWeek.LATER, false, false,
                    free == 0, waiting, s.waiting(), maximum)).state();
            var opening = weeks.opensAt(weeks.week(s.startsAt()));
            return new PublicClassRow(s.date(), descriptions.get(s.id()).description(), s.startTime(), s.endTime(),
                    free, state.name(), LocalDateTime.ofInstant(opening, weeks.zone()));
        }).toList();
        return new PublicTimetable(locale.toLanguageTag(), rows);
    }
}
