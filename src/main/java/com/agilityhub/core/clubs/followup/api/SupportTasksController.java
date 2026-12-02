package com.agilityhub.core.clubs.followup.api;

import com.agilityhub.core.clubs.followup.application.AttachmentService;
import com.agilityhub.core.clubs.followup.application.FollowupTransactions;
import com.agilityhub.core.clubs.followup.application.TaskService;
import com.agilityhub.core.clubs.followup.domain.AuthorRole;
import com.agilityhub.core.clubs.followup.domain.TaskState;
import com.agilityhub.core.clubs.followup.persistence.Task;
import com.agilityhub.core.clubs.followup.persistence.TaskRepository;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.platform.application.RequiresModule;
import com.agilityhub.core.shared.application.ClassSupportRoster;
import com.agilityhub.core.shared.application.contract.ContractErrors;
import com.agilityhub.core.shared.domain.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.media.Schema;
import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import static com.agilityhub.core.shared.domain.ErrorCode.*;

@RestController
@RequestMapping("/api/v1/instructor-support/classes/{classId}/students/{dogId}/tasks")
@RequiresModule(Module.TASKS)
@PreAuthorize("hasRole('MEMBER')")
public class SupportTasksController {
    public record SupportTask(@Schema(requiredMode = REQUIRED) String id, @Schema(requiredMode = REQUIRED) String text,
            @Schema(requiredMode = REQUIRED) TaskState state, @Schema(requiredMode = REQUIRED) long version,
            @Schema(requiredMode = REQUIRED) List<AttachmentsController.AttachmentResponse> attachments) { }
    public record SupportTaskCreate(@NotBlank @Size(max = 2000) String text) { }
    public enum Action { EDIT, COMPLETE, REOPEN, DELETE }
    public record SupportTaskChange(@NotNull Action action, @NotNull @PositiveOrZero Long version, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 2000) String text) { }
    private final ClassSupportRoster roster;
    private final TaskService tasks;
    private final TaskRepository repository;
    private final AttachmentService attachments;
    private final FollowupTransactions transactions;
    private final ObjectMapper mapper;

    public SupportTasksController(ClassSupportRoster roster, TaskService tasks, TaskRepository repository, AttachmentService attachments,
            FollowupTransactions transactions, ObjectMapper mapper) {
        this.roster = roster;
        this.tasks = tasks;
        this.repository = repository;
        this.attachments = attachments;
        this.transactions = transactions;
        this.mapper = mapper;
    }

    private Task.Actor actor(Jwt jwt, String classId, String dogId) {
        var profile = roster.requireStudent(jwt.getClaimAsString("memberId"), jwt.getSubject(), classId, dogId);
        return new Task.Actor(jwt.getSubject(), AuthorRole.INSTRUCTOR, profile.shortName());
    }

    @GetMapping
    @ContractErrors({FORBIDDEN, NOT_FOUND, MODULE_DISABLED, VALIDATION_ERROR, IMPERSONATION_DENIED})
    @Operation(summary = "supportStudentTasks", responses = @ApiResponse(responseCode = "200", useReturnTypeSchema = true))
    public List<SupportTask> supportStudentTasks(@PathVariable String classId, @PathVariable String dogId, @RequestParam(defaultValue = "0") int page,
            @AuthenticationPrincipal Jwt jwt) {
        actor(jwt, classId, dogId);
        if (page < 0) { throw new ApiException(VALIDATION_ERROR); }
        var records = tasks.list(dogId, null, true, false, page, 50);
        var files = attachments.byEntity("TASK", records.stream().map(Task::id).toList());
        return records.stream().map(task -> new SupportTask(task.id(), task.text(), task.state(), task.version(),
                files.getOrDefault(task.id(), List.of()).stream().map(AttachmentsController::response).toList())).toList();
    }

    @PreAuthorize("hasRole('MEMBER') and @instructorSupportAccess.requireStudent(#jwt.getClaimAsString('memberId'), #jwt.subject, #classId, #dogId) != null")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({FORBIDDEN, NOT_FOUND, MODULE_DISABLED, VALIDATION_ERROR, DOG_NOT_ACTIVE, IDEMPOTENCY_KEY_REUSED, IMPERSONATION_DENIED})
    @Operation(summary = "createSupportTask", responses = @ApiResponse(responseCode = "201", useReturnTypeSchema = true))
    public SupportTask createSupportTask(@PathVariable String classId, @PathVariable String dogId, @Valid @RequestBody SupportTaskCreate request,
            @RequestHeader("Idempotency-Key") UUID key, @AuthenticationPrincipal Jwt jwt) {
        return transactions.keyed(201, () -> {
            var task = tasks.create(dogId, request.text(), List.of(), actor(jwt, classId, dogId));
            return new SupportTask(task.id(), task.text(), task.state(), task.version(), List.of());
        }, KeyedAnswers.json(mapper));
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ContractErrors({FORBIDDEN, NOT_FOUND, MODULE_DISABLED, VALIDATION_ERROR, STALE_VERSION, TASK_ALREADY_DONE, TASK_NOT_DONE, IMPERSONATION_DENIED})
    @Operation(summary = "changeSupportTask", responses = @ApiResponse(responseCode = "204", description = "Updated"))
    public void changeSupportTask(@PathVariable String classId, @PathVariable String dogId, @PathVariable String id,
            @Valid @RequestBody SupportTaskChange change, @AuthenticationPrincipal Jwt jwt) {
        transactions.run(() -> {
            var by = actor(jwt, classId, dogId);
            var task = repository.findById(id).filter(t -> t.deletedAt() == null && dogId.equals(t.dogId())).orElseThrow(() -> new ApiException(NOT_FOUND));
            if (!change.version().equals(task.version())) { throw new ApiException(STALE_VERSION); }
            switch (change.action()) {
                case EDIT -> tasks.updateText(task, change.text(), change.version(), by);
                case COMPLETE -> tasks.complete(task, by);
                case REOPEN -> tasks.reopen(task, by);
                case DELETE -> tasks.delete(task, by);
            }
            return null;
        });
    }
}
