package com.agilityhub.core.clubs.bookings.api;

import com.agilityhub.core.clubs.bookings.application.PublicClassSchedule;
import com.agilityhub.core.shared.application.contract.ContractErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import static com.agilityhub.core.shared.domain.ErrorCode.*;

@RestController
public class PublicClassScheduleController {
    private final PublicClassSchedule schedule;

    public PublicClassScheduleController(PublicClassSchedule schedule) { this.schedule = schedule; }

    @GetMapping("/api/v1/public/class-schedule")
    @SecurityRequirements
    @ContractErrors({NOT_FOUND, UNKNOWN_HOST, RATE_LIMITED})
    @Operation(summary = "Public class timetable", description = "Anonymous, host-selected club. Disabled by default. "
            + "S08 W0 through W2 in club time. Availability excludes live FIFO offers. Individual eligibility is checked in the member app.")
    public PublicClassSchedule.PublicTimetable timetable(@RequestHeader(value = "Accept-Language", required = false) String language,
            HttpServletResponse response) {
        var result = schedule.read(language);
        response.setHeader("Cache-Control", "no-store");
        response.addHeader("Vary", "Accept-Language");
        response.setHeader("Content-Language", result.language());
        return result;
    }
}
