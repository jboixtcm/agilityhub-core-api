package com.agilityhub.core.clubs.common.application;

import com.agilityhub.core.clubs.bookings.application.BookableClassesQuery;
import com.agilityhub.core.platform.persistence.Club;
import com.agilityhub.core.platform.persistence.ClubRepository;
import com.agilityhub.core.shared.application.TenantContext;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class WeekOpeningPreparation {
    private static final Logger LOG = LoggerFactory.getLogger(WeekOpeningPreparation.class);
    private final ClubRepository clubs;
    private final BookableClassesQuery bookings;
    private final Clock clock;

    public WeekOpeningPreparation(ClubRepository clubs, BookableClassesQuery bookings, Clock clock) {
        this.clubs = clubs;
        this.bookings = bookings;
        this.clock = clock;
    }

    // Each replica prepares its own read cache. Only the normal scheduler publishes the opening.
    @Scheduled(cron = "30 * * * * *")
    public void prepare() {
        for (var club : clubs.schedulableClubs()) {
            if (club.status() == Club.Status.SUSPENDED) { continue; }
            try (var scope = TenantContext.open(club.id())) {
                bookings.prepareOpening(clock.instant());
            } catch (RuntimeException failure) {
                LOG.warn("Booking cache preparation failed club={}", club.id(), failure);
            }
        }
    }
}
