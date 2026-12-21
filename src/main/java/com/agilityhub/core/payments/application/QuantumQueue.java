package com.agilityhub.core.payments.application;

import com.agilityhub.core.shared.application.CurrentUser;
import com.agilityhub.core.shared.application.PrivateFileStorageSettings;
import com.agilityhub.core.shared.application.PrivateFiles;
import com.agilityhub.core.shared.application.TenantContext;
import com.agilityhub.core.shared.application.lists.ListAccess;
import com.agilityhub.core.shared.domain.ApiException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import static com.agilityhub.core.shared.domain.ErrorCode.*;

/**
 * Private filesystem handoff. A provisioned folder grants one account of one tenant access.
 * No API key or bank file enters the handoff. Only the worker owns the shared accounting journal.
 */
@Service
public class QuantumQueue {
    public enum QuantumOperation { prepare, resume, register, validate, reserve, verify }
    public record QuantumRow(String number, int customerId, long totalMinor, String note, List<Long> parts) { }
    public record QuantumCommand(
            QuantumOperation cmd,
            String month,
            @Schema(requiredMode = NOT_REQUIRED) UUID exportId,
            @Schema(requiredMode = NOT_REQUIRED) String token,
            @Schema(requiredMode = NOT_REQUIRED) List<String> exempt,
            @Schema(requiredMode = NOT_REQUIRED) List<QuantumRow> selection) { }
    public record QuantumReply(
            boolean enabled,
            @Schema(requiredMode = NOT_REQUIRED) UUID jobId,
            String state,
            @Schema(requiredMode = NOT_REQUIRED) QuantumResult result) { }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record QuantumResult(
            String stage,
            @Schema(requiredMode = NOT_REQUIRED) String message,
            @Schema(requiredMode = NOT_REQUIRED) String reference,
            @Schema(requiredMode = NOT_REQUIRED) String date,
            @Schema(requiredMode = NOT_REQUIRED) String year,
            @Schema(requiredMode = NOT_REQUIRED) String first,
            @Schema(requiredMode = NOT_REQUIRED) String last,
            @Schema(requiredMode = NOT_REQUIRED) Integer count,
            @Schema(requiredMode = NOT_REQUIRED) Long totalMinor,
            @Schema(requiredMode = NOT_REQUIRED) Integer number,
            @Schema(requiredMode = NOT_REQUIRED) Integer excluded,
            @Schema(requiredMode = NOT_REQUIRED) Integer created,
            @Schema(requiredMode = NOT_REQUIRED) Integer registered,
            @Schema(requiredMode = NOT_REQUIRED) Integer newRemaining,
            @Schema(requiredMode = NOT_REQUIRED) Boolean historical,
            @Schema(requiredMode = NOT_REQUIRED) String token,
            @Schema(requiredMode = NOT_REQUIRED) List<QuantumRow> rows,
            @Schema(requiredMode = NOT_REQUIRED) Integer bank,
            @Schema(requiredMode = NOT_REQUIRED) Integer previous,
            @Schema(requiredMode = NOT_REQUIRED) Integer commentOnly,
            @Schema(requiredMode = NOT_REQUIRED) Long pendingMinor,
            @Schema(requiredMode = NOT_REQUIRED) Long assignedMinor,
            @Schema(requiredMode = NOT_REQUIRED) Integer postings,
            @Schema(requiredMode = NOT_REQUIRED) Integer done) { }
    record Job(String club, String actor, UUID id, long submitted, QuantumCommand command) { }
    private final Environment environment;
    private final Clock clock;
    private final ObjectMapper mapper;

    public QuantumQueue(Environment environment, Clock clock, ObjectMapper mapper) {
        this.environment = environment;
        this.clock = clock;
        this.mapper = mapper;
    }

    private Path mailbox() {
        String club = TenantContext.require();
        String actor = ListAccess.account();
        CurrentUser current = CurrentUser.current();
        if (!ListAccess.admin() || current == null || !actor.equals(current.accountId())
                || current.impersonation() != null || current.support() != null) { throw new ApiException(FORBIDDEN); }
        if (!"filesystem".equals(environment.getProperty("core.storage.mode"))
                || !club.matches("[a-zA-Z0-9_-]{1,80}") || !actor.matches("[a-zA-Z0-9_-]{1,80}")) { return null; }
        var storage = PrivateFileStorageSettings.from(environment);
        var root = storage.directory("quantum");
        var box = PrivateFiles.resolve(root, club + "/" + actor);
        return Files.isRegularFile(PrivateFiles.resolve(box, "enabled"), LinkOption.NOFOLLOW_LINKS) ? box : null;
    }

    public byte[] extension() {
        Path box = mailbox();
        if (box == null) { throw new ApiException(NOT_FOUND); }
        Path zip = PrivateFiles.resolve(box.getParent(), "extension.zip");
        try {
            if (!Files.isRegularFile(zip, LinkOption.NOFOLLOW_LINKS) || Files.size(zip) > 1048576) {
                throw new ApiException(NOT_FOUND);
            }
            return Files.readAllBytes(zip);
        } catch (IOException e) { throw new ApiException(INTERNAL_ERROR); }
    }

    public QuantumReply status(UUID id) {
        Path box = mailbox();
        if (id == null) { return new QuantumReply(box != null, null, "capability", null); }
        if (box == null) { throw new ApiException(NOT_FOUND); }
        Path response = PrivateFiles.resolve(box, id + ".reply");
        try {
            if (Files.isRegularFile(response, LinkOption.NOFOLLOW_LINKS)) {
                if (Files.size(response) > 1048576) { throw new ApiException(INVALID_STATE); }
                QuantumResult result = mapper.readValue(Files.readAllBytes(response), QuantumResult.class);
                return new QuantumReply(true, id, result.stage().equals("progress") ? "pending" : "finished", result);
            }
            if (!Files.isRegularFile(PrivateFiles.resolve(box, id + ".job"), LinkOption.NOFOLLOW_LINKS)
                    && !Files.isRegularFile(PrivateFiles.resolve(box, id + ".running"), LinkOption.NOFOLLOW_LINKS)) {
                throw new ApiException(NOT_FOUND);
            }
            return new QuantumReply(true, id, "pending", null);
        } catch (IOException e) { throw new ApiException(INTERNAL_ERROR); }
    }

    public QuantumReply submit(QuantumCommand command) {
        Path box = mailbox();
        if (box == null) { throw new ApiException(NOT_FOUND); }
        if (command.cmd() == null || (command.cmd() == QuantumOperation.prepare) != (command.exportId() != null)
                || (command.cmd() == QuantumOperation.validate) != (command.exempt() != null)
                || (command.cmd() == QuantumOperation.reserve) != (command.selection() != null)
                || (command.cmd() != QuantumOperation.prepare && command.cmd() != QuantumOperation.resume
                && (command.token() == null || !command.token().matches("[0-9a-f]{48}")))) { throw new ApiException(VALIDATION_ERROR); }
        UUID id = UUID.randomUUID();
        Job job = new Job(TenantContext.require(), ListAccess.account(), id, clock.instant().getEpochSecond(), command);
        try {
            byte[] data = mapper.writeValueAsBytes(job);
            if (data.length > 524288) { throw new ApiException(VALIDATION_ERROR); }
            Path temp = Files.createTempFile(box, ".submit-", ".tmp",
                    PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            try {
                Files.write(temp, data, StandardOpenOption.WRITE, StandardOpenOption.SYNC);
                Files.move(temp, PrivateFiles.resolve(box, id + ".job"), StandardCopyOption.ATOMIC_MOVE);
            } finally { Files.deleteIfExists(temp); }
            return new QuantumReply(true, id, "pending", null);
        } catch (IOException e) { throw new ApiException(INTERNAL_ERROR); }
    }
}
