package com.agilityhub.core.clubs.bookings.api;

import com.agilityhub.core.clubs.bookings.application.*;
import com.agilityhub.core.shared.application.IdempotentOperation;
import com.agilityhub.core.shared.application.contract.ContractErrors;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import static com.agilityhub.core.clubs.bookings.api.InstructorContracts.*;
import static com.agilityhub.core.shared.domain.ErrorCode.*;

@RestController
@RequestMapping("/api/v1/instructor-support")
@PreAuthorize("hasRole('MEMBER')")
public class InstructorSupportController {
    private final InstructorSupportAccess access;
    private final InstructorDayQuery days;
    private final AttendanceSheetQuery sheets;
    private final AttendanceSheetService saves;
    private final BookingTransactions transactions;
    private final ObjectMapper mapper;

    public InstructorSupportController(InstructorSupportAccess access, InstructorDayQuery days, AttendanceSheetQuery sheets,
            AttendanceSheetService saves, BookingTransactions transactions, ObjectMapper mapper) {
        this.access = access;
        this.days = days;
        this.sheets = sheets;
        this.saves = saves;
        this.transactions = transactions;
        this.mapper = mapper;
    }

    @GetMapping("/day")
    @ContractErrors({FORBIDDEN, IMPERSONATION_DENIED})
    @Operation(summary = "supportDay", description = "Assigned classes for the signed-in instructor support member.",
            responses = @ApiResponse(responseCode = "200", useReturnTypeSchema = true))
    public InstructorDay supportDay(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal Jwt jwt) {
        var profile = access.profile(jwt.getClaimAsString("memberId"), jwt.getSubject());
        var caller = new AttendanceCaller(jwt.getSubject(), profile.shortName(), false, profile.id());
        return mapper.convertValue(days.supportDay(date, caller), InstructorDay.class);
    }

    @GetMapping("/classes/{id}/attendance")
    @ContractErrors({NOT_FOUND, FORBIDDEN, IMPERSONATION_DENIED})
    @Operation(summary = "supportAttendance", responses = @ApiResponse(responseCode = "200", useReturnTypeSchema = true))
    public AttendanceSheet supportAttendance(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        var caller = access.classCaller(jwt.getClaimAsString("memberId"), jwt.getSubject(), id);
        return mapper.convertValue(sheets.sheet(id, caller), AttendanceSheet.class);
    }

    // Method security runs before a stored idempotent response can be replayed.
    @PreAuthorize("hasRole('MEMBER') and @instructorSupportAccess.classCaller(#jwt.getClaimAsString('memberId'), #jwt.subject, #id) != null")
    @PutMapping("/classes/{id}/attendance")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, FORBIDDEN, STALE_VERSION, INVALID_STATE, ATTENDANCE_NOT_OPEN, ATTENDANCE_WINDOW_CLOSED,
            ATTENDANCE_NOTIFIED_FINAL, ATTENDANCE_BOOKING_NOT_ACTIVE, INSTRUCTOR_NOTICE_DISABLED, IDEMPOTENCY_KEY_REUSED, IMPERSONATION_DENIED})
    @Operation(summary = "saveSupportAttendance", responses = @ApiResponse(responseCode = "200", useReturnTypeSchema = true))
    public AttendanceSheet saveSupportAttendance(@PathVariable String id, @Valid @RequestBody AttendanceSaveRequest request,
            @RequestHeader("Idempotency-Key") @Schema(format = "uuid") UUID key, @AuthenticationPrincipal Jwt jwt) {
        var items = request.items().stream().map(i -> new AttendanceSheetService.Item(i.bookingId(), i.state())).toList();
        return transactions.write(List.of(id), () -> {
            var caller = access.classCaller(jwt.getClaimAsString("memberId"), jwt.getSubject(), id);
            IdempotentOperation.lock();
            var sheet = mapper.convertValue(saves.save(id, request.version(), items, caller), AttendanceSheet.class);
            try { IdempotentOperation.complete(200, mapper.writeValueAsBytes(sheet)); }
            catch (JsonProcessingException e) { throw new IllegalStateException(e); }
            return sheet;
        });
    }
}
