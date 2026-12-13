package com.agilityhub.core.clubs.scheduling.api;

import com.agilityhub.core.clubs.scheduling.application.*;
import com.agilityhub.core.clubs.scheduling.domain.*;
import com.agilityhub.core.shared.application.contract.*;
import com.agilityhub.core.platform.application.RequiresModule;
import com.agilityhub.core.platform.application.Module;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import static com.agilityhub.core.shared.application.contract.ApiContracts.*;
import static com.agilityhub.core.shared.domain.ErrorCode.*;
import static com.agilityhub.core.clubs.scheduling.api.SchedulingContracts.*;
import static com.agilityhub.core.clubs.scheduling.api.SchedulingRequests.*;

/** S06 planning, calendar and ring occupancy. */
@RestController
public class SchedulingController {
    private final WeekValidationUseCase validation; private final CalendarQuery calendarQuery; private final ClassSessionService sessions;
    private final ClassCancellationUseCase cancellations; private final RingBlockService ringBlocks; private final DayGridQuery grid;
    private final SessionProjection projections; private final SchedulingLists schedulingLists; private final SchedulingEvents events;
    private final SchedulingContractAccess access;
    private final TemplateQuery templates;
    private final TemplateService templateWrites;
    private final CoverageQuery coverage;
    private final WeekGenerationUseCase planning;
    private final com.agilityhub.core.shared.application.lists.ListEngine lists;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper;
    public SchedulingController(SchedulingContractAccess access, TemplateQuery templates, TemplateService templateWrites,
            CoverageQuery coverage, WeekGenerationUseCase planning, com.agilityhub.core.shared.application.lists.ListEngine lists,
            com.fasterxml.jackson.databind.ObjectMapper mapper, WeekValidationUseCase validation, CalendarQuery calendarQuery, ClassSessionService sessions,
            ClassCancellationUseCase cancellations, RingBlockService ringBlocks, DayGridQuery grid, SessionProjection projections, SchedulingLists schedulingLists, SchedulingEvents events) {
        this.validation=validation; this.calendarQuery=calendarQuery; this.sessions=sessions; this.cancellations=cancellations; this.ringBlocks=ringBlocks;
        this.grid=grid; this.projections=projections; this.schedulingLists=schedulingLists; this.events=events;
        this.access = access; this.templates = templates; this.templateWrites = templateWrites; this.coverage = coverage;
        this.planning = planning; this.lists = lists; this.mapper = mapper;
    }
    private <T> T view(Object source, Class<T> type) { return mapper.convertValue(source, type); }


    @GetMapping("/api/v1/calendar/time-bands")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, IMPERSONATION_DENIED})
    @Operation(summary = "dailyTimeBands", description = "The generated week's frozen time bands for a club-local date. configured=false before generation. Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "Daily time bands", useReturnTypeSchema = true))
    public DailyTimeBands.Day timeBands(@RequestParam java.time.LocalDate date) {
        access.tenant(); return planning.timeBands(date);
    }

    @GetMapping("/api/v1/week-templates")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "templates", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "WeekTemplates", useReturnTypeSchema = true))
    public WeekTemplates templates(@RequestParam(required = false) TemplateKind kind, @RequestParam(required = false) Boolean active) {
        access.tenant();
        return view(templates.list(kind, active), WeekTemplates.class);
    }

    @PostMapping("/api/v1/week-templates")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, DUPLICATE_NAME, TEMPLATE_KIND_MISMATCH})
    @Operation(summary = "createTemplate", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "201", description = "WeekTemplate", useReturnTypeSchema = true))
    public WeekTemplate createTemplate(@Valid @RequestBody WeekTemplateCreateRequest request) {
        access.tenant();
        return view(templateWrites.create(request.name(), request.kind(), request.copyFromId()), WeekTemplate.class);
    }

    @GetMapping("/api/v1/week-templates/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "template", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "WeekTemplate", useReturnTypeSchema = true))
    public WeekTemplate template(@PathVariable String id) {
        access.tenant();
        return view(templates.get(id), WeekTemplate.class);
    }

    @PatchMapping("/api/v1/week-templates/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, STALE_VERSION, DUPLICATE_NAME})
    @Operation(summary = "patchTemplate", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "WeekTemplate", useReturnTypeSchema = true))
    public WeekTemplate patchTemplate(@PathVariable String id, @Valid @RequestBody WeekTemplatePatchRequest request) {
        access.tenant();
        return view(templateWrites.patch(id, request.version, request.patch()), WeekTemplate.class);
    }

    @PostMapping("/api/v1/week-templates/{id}/bands")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, BAND_OVERLAP, INVALID_TIME_RANGE, INVALID_SLOT_GRANULARITY, OUTSIDE_OPENING_HOURS})
    @Operation(summary = "createBand", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "201", description = "WeekTemplate", useReturnTypeSchema = true))
    public WeekTemplate createBand(@PathVariable String id, @Valid @RequestBody TimeBandCreateRequest request) {
        access.tenant();
        return view(templateWrites.addBand(id, request.startTime(), request.endTime()), WeekTemplate.class);
    }

    @PatchMapping("/api/v1/week-templates/{id}/bands/{bandId}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, STALE_VERSION, BAND_OVERLAP, INVALID_TIME_RANGE, INVALID_SLOT_GRANULARITY, OUTSIDE_OPENING_HOURS})
    @Operation(summary = "patchBand", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "WeekTemplate", useReturnTypeSchema = true))
    public WeekTemplate patchBand(@PathVariable String id, @PathVariable String bandId, @Valid @RequestBody TimeBandPatchRequest request) {
        access.tenant();
        return view(templateWrites.patchBand(id, bandId, request.version(), request.startTime(), request.endTime()), WeekTemplate.class);
    }

    @DeleteMapping("/api/v1/week-templates/{id}/bands/{bandId}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, BAND_NOT_EMPTY})
    @Operation(summary = "deleteBand", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "204", description = "void", content = @Content))
    public void deleteBand(@PathVariable String id, @PathVariable String bandId) {
        access.tenant();
        templateWrites.deleteBand(id, bandId);
    }

    @PostMapping("/api/v1/week-templates/{id}/classes")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, TOO_MANY_INSTRUCTORS, LEVEL_REQUIRED, DESCRIPTION_REQUIRED, PLACEMENT_RING_MISMATCH})
    @Operation(summary = "createTemplateClass", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT. placementId (S16 R-16-13): the planned placement, with COURSES, of the class's ring. References (INC-40, E11-T10): instructorIds empty is 400 VALIDATION_ERROR fieldErrors[{instructorIds, NotEmpty}], repeated ids [{instructorIds, INVALID_VALUE}], more than classes.maxInstructorsPerClass 422 TOO_MANY_INSTRUCTORS; a newly chosen level, instructor or ring must be active (else 400 VALIDATION_ERROR fieldErrors[{levelIds|instructorIds|ringId, INVALID_VALUE}]).", responses = @ApiResponse(responseCode = "201", description = "WeekTemplate", useReturnTypeSchema = true))
    public WeekTemplate createTemplateClass(@PathVariable String id, @Valid @RequestBody TemplateClassCreateRequest request) {
        access.tenant();
        return view(templateWrites.addClass(id, request.bandId(), request.dayOfWeek(), request.instructorIds(), request.ringId(), request.levelIds(), request.capacity(), request.description(), request.placementId()), WeekTemplate.class);
    }

    @PatchMapping("/api/v1/week-templates/{id}/classes/{classId}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, STALE_VERSION, TOO_MANY_INSTRUCTORS, LEVEL_REQUIRED, DESCRIPTION_REQUIRED, PLACEMENT_RING_MISMATCH})
    @Operation(summary = "patchTemplateClass", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT. placementId (S16 R-16-13): the planned placement, with COURSES, of the class's ring; a new ring is checked against the kept placement; without COURSES a new ring drops the hidden planned placement. References (INC-40, E11-T10): instructorIds empty is 400 VALIDATION_ERROR fieldErrors[{instructorIds, NotEmpty}], repeated ids [{instructorIds, INVALID_VALUE}], more than classes.maxInstructorsPerClass 422 TOO_MANY_INSTRUCTORS; a newly chosen level, instructor or ring must be active (else 400 VALIDATION_ERROR fieldErrors[{levelIds|instructorIds|ringId, INVALID_VALUE}]), while the ones the class already has may have become inactive and stay (S05 R-05-03, R-06-05).", responses = @ApiResponse(responseCode = "200", description = "WeekTemplate", useReturnTypeSchema = true))
    public WeekTemplate patchTemplateClass(@PathVariable String id, @PathVariable String classId, @Valid @RequestBody TemplateClassPatchRequest request) {
        access.tenant();
        return view(templateWrites.patchClass(id, classId, request.version, request.patch()), WeekTemplate.class);
    }

    @DeleteMapping("/api/v1/week-templates/{id}/classes/{classId}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "deleteTemplateClass", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "204", description = "void", content = @Content))
    public void deleteTemplateClass(@PathVariable String id, @PathVariable String classId) {
        access.tenant();
        templateWrites.deleteClass(id, classId);
    }

    @GetMapping("/api/v1/coverage")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, LEVELS_DISABLED})
    @Operation(summary = "coverage", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply. Exactly one of templateId (optional saturdayTemplateId) or weekId is required. Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "Coverage", useReturnTypeSchema = true))
    public Coverage coverage(@RequestParam(required = false) String templateId, @RequestParam(required = false) String saturdayTemplateId, @RequestParam(required = false) String weekId) {
        access.tenant();
        return view(coverage.get(templateId, saturdayTemplateId, weekId), Coverage.class);
    }

    @GetMapping("/api/v1/weeks")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ListContract(filterable = {"id", "startDate", "state"}, sortable = {"startDate"}, paged = true, searchable = false,
            fields = {"id", "isoYear", "isoWeek", "startDate", "endDate", "state", "generatedAt", "validatedAt", "weekdayTemplateName", "saturdayTemplateName", "classCounts"})
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "weeks", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply. With fields an item has id and the requested keys only (CONVENCIONS_API §4). Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "ListPage<WeekListItem>", useReturnTypeSchema = true))
    @SuppressWarnings({"unchecked", "rawtypes"})
    public ListPage<WeekListItem> weeks(@io.swagger.v3.oas.annotations.Parameter(hidden = true) @RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        access.tenant();
        // CONVENCIONS_API §4: the engine rows are sparse with `fields`, as WeekListItem publishes (only `id` required).
        return (ListPage) lists.list("weeks", params);
    }

    @GetMapping("/api/v1/weeks/generation-candidates")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "generationCandidates", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "GenerationCandidates", useReturnTypeSchema = true))
    public GenerationCandidates generationCandidates() {
        access.tenant();
        return view(planning.candidates(), GenerationCandidates.class);
    }

    @PostMapping("/api/v1/weeks")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ApiResponse(responseCode = "200", description = "Existing week", useReturnTypeSchema = true)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "createWeek", description = "Roles: ADMIN. Tenant and role guards apply. 200 for an existing week; 201 for a new week. startDate must be Monday. Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "201", description = "Week", useReturnTypeSchema = true))
    public Week createWeek(@Valid @RequestBody WeekCreateRequest request, jakarta.servlet.http.HttpServletResponse response) {
        access.tenant();
        var result = planning.create(request.startDate());
        response.setStatus(result.created() ? 201 : 200);
        return view(result.week(), Week.class);
    }

    @GetMapping("/api/v1/weeks/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "week", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "Week", useReturnTypeSchema = true))
    public Week week(@PathVariable String id) {
        access.tenant();
        return view(planning.get(id), Week.class);
    }

    @PostMapping("/api/v1/weeks/{id}/generation")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, WEEK_ALREADY_GENERATED, TEMPLATE_INCONSISTENT, TEMPLATE_KIND_MISMATCH, WEEK_IN_PAST, INVALID_STATE, STALE_VERSION, IDEMPOTENCY_KEY_REUSED})
    @Operation(summary = "generate", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "GenerationResult", useReturnTypeSchema = true))
    public GenerationResult generate(@PathVariable String id, @Valid @RequestBody GenerationRequest request, @RequestHeader("Idempotency-Key") @Schema(format = "uuid") java.util.UUID idempotencyKey) {
        access.tenant();
        return view(planning.generate(id, request.weekdayTemplateId(), request.saturdayTemplateId()), GenerationResult.class);
    }

    @DeleteMapping("/api/v1/weeks/{id}/generation")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, INVALID_STATE, STALE_VERSION})
    @Operation(summary = "undoWeekGeneration", description = "Roles: ADMIN. Remove template drafts from the latest generated week. The observed generation timestamp protects retries.", responses = @ApiResponse(responseCode = "204", description = "Week reset to pending"))
    public void undoWeekGeneration(@PathVariable String id, @RequestParam java.time.Instant generatedAt) {
        access.tenant();
        planning.undoGeneration(id, generatedAt);
    }

    @PostMapping("/api/v1/weeks/{id}/validation")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, WEEK_INCONSISTENT, NOTHING_TO_VALIDATE})
    @Operation(summary = "validateWeek", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT. "
            + "A VALIDATED week that still holds DRAFT classes validates them again and keeps its `validatedAt` (T-06-23, E5-T28).", responses = @ApiResponse(responseCode = "200", description = "ValidationResult", useReturnTypeSchema = true))
    public ValidationResult validateWeek(@PathVariable String id, @Valid @RequestBody EmptyRequest request) {
        access.tenant();
        access.week(id);
        return view(validation.validate(id), ValidationResult.class);
    }

    @GetMapping("/api/v1/weeks/{id}/calendar")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "calendar", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "WeekCalendar", useReturnTypeSchema = true))
    public WeekCalendar calendar(@PathVariable String id, @RequestParam(defaultValue = "ACTIVE") CalendarFilter filter) {
        access.tenant();
        access.week(id);
        return view(calendarQuery.get(id, filter.name()), WeekCalendar.class);
    }

    @GetMapping("/api/v1/class-sessions")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ListContract(filterable = {"id", "date", "state", "ringId", "instructorId", "levelId", "weekId"}, sortable = {"startsAt", "date"}, paged = true, searchable = false,
            fields = {"id", "weekId", "date", "startTime", "endTime", "startsAt", "endsAt", "ringId", "levelIds", "instructorIds", "capacity", "capacityMode", "description",
                    "displayDescription", "state", "counters", "atRisk", "riskExempt", "cancellation", "origin", "version", "inconsistencyIds", "placementId", "notes"})
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "classes", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply. MEMBER cannot list classes; use day-grid or class detail. With fields an item has id and the requested keys only (CONVENCIONS_API §4). Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "ListPage<ClassSessionListItem>", useReturnTypeSchema = true))
    public ListPage<ClassSessionListItem> classes(@io.swagger.v3.oas.annotations.Parameter(hidden = true) @RequestParam org.springframework.util.MultiValueMap<String,String> params) {
        access.tenant();
        return (ListPage) schedulingLists.list(lists, "class-sessions", params);
    }

    @PostMapping("/api/v1/class-sessions")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, INVALID_TIME_RANGE, INVALID_SLOT_GRANULARITY, OUTSIDE_OPENING_HOURS, TOO_MANY_INSTRUCTORS, LEVEL_REQUIRED, DESCRIPTION_REQUIRED, RING_HAS_BOOKINGS, RING_BLOCKED, PLACEMENT_RING_MISMATCH})
    @Operation(summary = "createClass", description = "Manual start and end times accept any whole minute within opening hours. Template bands and classes.slotMinutes are suggestions, not restrictions on manual classes. Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT. "
            + "In a VALIDATED week the class is ACTIVE; otherwise it is a DRAFT and its week's `version` goes up by one, so a concurrent "
            + "validation of the week runs again and validates it too (T-06-23, E5-T28). placementId (S16 R-16-13): the planned placement, with COURSES, "
            + "of the class's ring."
            + " References (INC-40, E11-T10): instructorIds empty is 400 VALIDATION_ERROR fieldErrors[{instructorIds, NotEmpty}], repeated ids [{instructorIds, INVALID_VALUE}], more than classes.maxInstructorsPerClass 422 TOO_MANY_INSTRUCTORS; a newly chosen level, instructor or ring must be active (else 400 VALIDATION_ERROR fieldErrors[{levelIds|instructorIds|ringId, INVALID_VALUE}]).", responses = @ApiResponse(responseCode = "201", description = "ClassSession", useReturnTypeSchema = true))
    public ClassSession createClass(@Valid @RequestBody ClassSessionCreateRequest request) {
        access.tenant();
        return view(projections.session(sessions.create(request.date(),request.startTime(),request.endTime(),request.ringId(),request.levelIds(),request.instructorIds(),request.capacity(),request.description(),Boolean.TRUE.equals(request.cancelBookings()),request.placementId()),false,java.util.List.of()),ClassSession.class);
    }

    @GetMapping("/api/v1/class-sessions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','MEMBER')")
    @ApiResponse(responseCode = "200", description = "ADMIN/INSTRUCTOR or MEMBER projection", content = @Content(schema = @Schema(anyOf = {ClassSession.class, ClassSessionMemberView.class})))
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "classSession", description = "Roles: ADMIN, INSTRUCTOR, MEMBER. Tenant and role guards apply. MEMBER including impersonation sees only ACTIVE/FINISHED; no notes or instructor counts. Instructor visibility follows R-06-12. ADMIN/INSTRUCTOR also get instructorNames[] and ring (null without a ring). Tenant comes from the JWT.")
    public Object classSession(@PathVariable String id) {
        access.tenant();
        access.classSession(id);
        return projections.detail(sessions.require(id));
    }

    @PatchMapping("/api/v1/class-sessions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, STALE_VERSION, INVALID_STATE, CAPACITY_BELOW_BOOKINGS, INVALID_TIME_RANGE, INVALID_SLOT_GRANULARITY, OUTSIDE_OPENING_HOURS, TOO_MANY_INSTRUCTORS, LEVEL_REQUIRED, DESCRIPTION_REQUIRED, RING_HAS_BOOKINGS, RING_BLOCKED, PLACEMENT_RING_MISMATCH})
    @Operation(summary = "patchClass", description = "FINISHED permits only notes and instructorIds. CANCELLED permits only notes. Manual start and end times accept any whole minute within opening hours and may be edited independently. Roles: ADMIN. Tenant and role guards apply. The date field is forbidden (400 VALIDATION_ERROR). Tenant comes from the JWT. placementId (S16 R-16-13): the planned placement, with COURSES, of the class's ring; a new ring is checked against the kept placement; without COURSES a new ring drops the hidden planned placement. References (INC-40, E11-T10): instructorIds empty is 400 VALIDATION_ERROR fieldErrors[{instructorIds, NotEmpty}], repeated ids [{instructorIds, INVALID_VALUE}], more than classes.maxInstructorsPerClass 422 TOO_MANY_INSTRUCTORS; a newly chosen level, instructor or ring must be active (else 400 VALIDATION_ERROR fieldErrors[{levelIds|instructorIds|ringId, INVALID_VALUE}]), while the ones the class already has may have become inactive and stay (S05 R-05-03, R-06-05). A reorder of instructorIds is stored as sent but is no change: no diff entry, no N-08b (R-06-09).", responses = @ApiResponse(responseCode = "200", description = "ClassSession", useReturnTypeSchema = true))
    public ClassSession patchClass(@PathVariable String id, @Valid @RequestBody ClassSessionPatchRequest request) {
        access.tenant();
        access.classSession(id);
        return view(projections.session(sessions.patch(id,request.version,request.patch(),Boolean.TRUE.equals(request.cancelBookings)),false,java.util.List.of()),ClassSession.class);
    }

    @GetMapping("/api/v1/class-sessions/{id}/cancellation-preview")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "classCancellationPreview", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT. INC-40 (E11-T10): a booking whose member is erased (R-14-15) is a row with the neutral memberName (lists.erasedMember), no channels and phoneCount 0; one whose dog is gone has an empty dogName and a null levelName.", responses = @ApiResponse(responseCode = "200", description = "CancellationPreview", useReturnTypeSchema = true))
    public CancellationPreview classCancellationPreview(@PathVariable String id) {
        access.tenant();
        access.classSession(id);
        return view(cancellations.preview(id),CancellationPreview.class);
    }

    @PostMapping("/api/v1/class-sessions/{id}/cancellation")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, INVALID_STATE, ADMIN_TEXT_REQUIRED, IDEMPOTENCY_KEY_REUSED})
    @Operation(summary = "cancelClass", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT. PLAN-02: refused with "
            + "409 INVALID_STATE once the class has started (startsAt at or before now), whatever the reason (CLUB_MANUAL or DELETED) or state; "
            + "nothing changes.", responses = @ApiResponse(responseCode = "200", description = "ClassSession", useReturnTypeSchema = true))
    public ClassSession cancelClass(@PathVariable String id, @Valid @RequestBody ClassCancellationRequest request, @RequestHeader("Idempotency-Key") @Schema(format = "uuid") java.util.UUID idempotencyKey) {
        access.tenant();
        access.classSession(id);
        return view(projections.session(cancellations.cancelByAdmin(id,ClassCancellationReason.valueOf(request.reason().name()),request.adminText(),events.actor()),false,java.util.List.of()),ClassSession.class);
    }

    @PostMapping("/api/v1/class-sessions/{id}/restoration")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, INVALID_STATE, CLASS_CONFLICT, RING_BLOCKED, RING_HAS_BOOKINGS})
    @Operation(summary = "restoreClass", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT. SCH-01: a CANCELLED class "
            + "whose start is still ahead and whose cancellation.reason is not DELETED becomes ACTIVE again, with cancellation null; anything else is "
            + "409 INVALID_STATE (a repeat included). The bookings, waiting-list entries and holds the cancellation removed are not restored and "
            + "nobody is notified: counters stay {booked: 0, waiting: 0}. The ring must still be free: another DRAFT/ACTIVE class of the ring at "
            + "that time is 409 CLASS_CONFLICT, an ACTIVE ring block 422 RING_BLOCKED, a live training booking 422 RING_HAS_BOOKINGS {bookings[]} "
            + "(never cancelled). Audited as CLASS_RESTORED.", responses = @ApiResponse(responseCode = "200", description = "ClassSession", useReturnTypeSchema = true))
    public ClassSession restoreClass(@PathVariable String id, @Valid @RequestBody EmptyRequest request) {
        access.tenant();
        access.classSession(id);
        return view(projections.session(sessions.restore(id),false,java.util.List.of()),ClassSession.class);
    }

    @PostMapping("/api/v1/class-sessions/{id}/risk-exemption")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, INVALID_STATE})
    @Operation(summary = "exemptClass", description = "Roles: ADMIN. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "ClassSession", useReturnTypeSchema = true))
    public ClassSession exemptClass(@PathVariable String id, @Valid @RequestBody RiskExemptionRequest request) {
        access.tenant();
        access.classSession(id);
        return view(projections.session(sessions.exemption(id,request.exempt()),false,java.util.List.of()),ClassSession.class);
    }

    @GetMapping("/api/v1/ring-blocks")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','MEMBER')")
    @ListContract(filterable = {"id", "ringId", "kind", "reason", "state", "from", "to"}, sortable = {"from"}, paged = true,
            fields = {"id", "ringId", "ringName", "ringColor", "from", "to", "date", "fromLocal", "toLocal", "kind", "reason", "activityId", "activityTitle", "state", "version",
                    "note", "createdByName"})
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "blocks", description = "Roles: ADMIN, INSTRUCTOR, MEMBER. Tenant and role guards apply. MEMBER rows leave out note and createdByName (as RingBlockMemberView), and asking for them in fields is INVALID_FILTER. Each row carries its ring's name and colour, a deactivated ring's included. q searches the ring's name and, for ADMIN and INSTRUCTOR, the note (S09 §2, E75). With fields an item has id and the requested keys only (CONVENCIONS_API §4). Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "ListPage<RingBlockListItem>", useReturnTypeSchema = true))
    public ListPage<RingBlockListItem> blocks(@io.swagger.v3.oas.annotations.Parameter(hidden = true) @RequestParam org.springframework.util.MultiValueMap<String,String> params) {
        access.tenant();
        return (ListPage) schedulingLists.list(lists, "ring-blocks", params);
    }

    @GetMapping("/api/v1/ring-blocks/filter-values")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    // CONVENCIONS_API §4 (E5-T24): filter-values takes no `fields`.
    @ListContract(filterable = {"id", "ringId", "kind", "reason", "state", "from", "to"}, sortable = {}, columns = {}, paged = false, exportable = false, acceptsFields = false)
    @ContractErrors({VALIDATION_ERROR, INVALID_FILTER, IMPERSONATION_DENIED})
    @Operation(summary = "blockFilterValues", description = "Roles: ADMIN, INSTRUCTOR (MEMBER → 403; impersonation → IMPERSONATION_DENIED). CONVENCIONS_API §4 for the register's universal filter (/entrenaments): the top 50 values of field (one of GET /ring-blocks' x-filterable fields; any other is INVALID_FILTER), each with its count over the whole set that filter selects, never one page; the filters on field itself are left out. Labels: the ring's name (a deactivated ring's included); any other field its value. q narrows the set as the list's search does. Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "FilterValues", useReturnTypeSchema = true))
    public com.agilityhub.core.shared.application.contract.ApiContracts.FilterValues blockFilterValues(@RequestParam String field,
            @io.swagger.v3.oas.annotations.Parameter(description = "The list's q: the ring's name or the block's note") @RequestParam(required = false) String q,
            @io.swagger.v3.oas.annotations.Parameter(description = "The list's filters (field:op:value, repeated); only x-filterable fields") @RequestParam(required = false) java.util.List<String> filter,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) @RequestParam org.springframework.util.MultiValueMap<String,String> params) {
        access.tenant();
        return schedulingLists.blockFilterValues(lists, field, params);
    }

    @GetMapping("/api/v1/ring-blocks/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','MEMBER')")
    @ApiResponse(responseCode = "200", description = "Staff or redacted MEMBER projection", content = @Content(schema = @Schema(anyOf = {RingBlock.class, RingBlockMemberView.class})))
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "block", description = "Roles: ADMIN, INSTRUCTOR, MEMBER. Tenant and role guards apply.  Tenant comes from the JWT.")
    public Object block(@PathVariable String id) {
        access.tenant();
        access.block(id);
        return projections.block(ringBlocks.require(id),projections.member());
    }

    @PostMapping("/api/v1/ring-blocks")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, INVALID_TIME_RANGE, INVALID_SLOT_GRANULARITY, OUTSIDE_OPENING_HOURS, RING_BLOCK_CONFLICT, RING_HAS_BOOKINGS, MODULE_DISABLED, IDEMPOTENCY_KEY_REUSED})
    @Operation(summary = "createBlock", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply. RESERVATION requires FREE_TRAINING; cancelBookings requires ADMIN. Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "201", description = "RingBlock", useReturnTypeSchema = true))
    public RingBlock createBlock(@Valid @RequestBody RingBlockCreateRequest request, @RequestHeader("Idempotency-Key") @Schema(format = "uuid") java.util.UUID idempotencyKey) {
        access.tenant();
        return view(projections.block(ringBlocks.create(request.ringId(),request.from(),request.to(),request.kind(),request.reason(),request.note(),Boolean.TRUE.equals(request.cancelBookings())),false),RingBlock.class);
    }

    @PatchMapping("/api/v1/ring-blocks/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, STALE_VERSION, INVALID_STATE, RING_BLOCK_CONFLICT, RING_BLOCK_MANAGED_BY_ACTIVITY, RING_HAS_BOOKINGS, INVALID_TIME_RANGE, INVALID_SLOT_GRANULARITY, OUTSIDE_OPENING_HOURS, MODULE_DISABLED})
    @Operation(summary = "patchBlock", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "RingBlock", useReturnTypeSchema = true))
    public RingBlock patchBlock(@PathVariable String id, @Valid @RequestBody RingBlockPatchRequest request) {
        access.tenant();
        access.block(id);
        return view(projections.block(ringBlocks.patch(id,request.version,request.patch(),Boolean.TRUE.equals(request.cancelBookings)),false),RingBlock.class);
    }

    @PostMapping("/api/v1/ring-blocks/{id}/cancellation")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED, INVALID_STATE, RING_BLOCK_MANAGED_BY_ACTIVITY})
    @Operation(summary = "cancelBlock", description = "Roles: ADMIN, INSTRUCTOR. Tenant and role guards apply.  Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "RingBlock", useReturnTypeSchema = true))
    public RingBlock cancelBlock(@PathVariable String id, @Valid @RequestBody EmptyRequest request) {
        access.tenant();
        access.block(id);
        return view(projections.block(ringBlocks.cancel(id),false),RingBlock.class);
    }

    @GetMapping("/api/v1/day-grid")
    @PreAuthorize("isAuthenticated() and (#view != 'instructor' or hasAnyRole('ADMIN','INSTRUCTOR'))")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "dayGrid", description = "Roles: ADMIN, INSTRUCTOR, MEMBER, AGILITYHUB_ADMIN. Tenant and role guards apply. Every authenticated role may use member view; instructor view requires INSTRUCTOR/ADMIN. Impersonation permits only member view. Tenant comes from the JWT.", responses = @ApiResponse(responseCode = "200", description = "DayGrid", useReturnTypeSchema = true))
    public DayGrid dayGrid(@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate date, @RequestParam(defaultValue = "member") @Schema(allowableValues = {"member", "instructor"}) String view, @RequestParam(required = false) ClassState state) {
        access.tenant();
        // CONVENCIONS_API §5-§6 (E5-T20): the error names its field, like every other 400 VALIDATION_ERROR.
        if (!java.util.Set.of("member", "instructor").contains(view)) {
            throw new com.agilityhub.core.shared.domain.ApiException(VALIDATION_ERROR, java.util.Map.of("field", "view",
                    "fieldErrors", java.util.List.of(java.util.Map.of("field", "view", "code", "INVALID_VALUE"))));
        }
        if (state != null && !view.equals("instructor")) { throw new com.agilityhub.core.shared.domain.ApiException(FORBIDDEN); }
        return view(grid.get(date,view.equals("instructor"),state),DayGrid.class);
    }
}
