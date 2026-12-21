package com.agilityhub.core.payments.api;

import com.agilityhub.core.payments.application.BillingContractAccess;
import com.agilityhub.core.payments.application.QuantumQueue;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.platform.application.RequiresModule;
import com.agilityhub.core.shared.application.RecentLogin;
import com.agilityhub.core.shared.application.contract.ContractErrors;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import static com.agilityhub.core.shared.domain.ErrorCode.*;

@RestController
@RequiresModule(Module.BILLING)
@PreAuthorize(BillingController.ADMIN)
public class QuantumController {
    private final QuantumQueue queue;
    private final BillingContractAccess access;

    public QuantumController(QuantumQueue queue, BillingContractAccess access) {
        this.queue = queue;
        this.access = access;
    }

    @GetMapping("/api/v1/billing/quantum")
    @ContractErrors({MODULE_DISABLED, NOT_FOUND, FORBIDDEN})
    @Operation(operationId = "quantumStatus", summary = "quantumStatus", description = BillingController.ROLES
            + "Check availability, or poll a private job of the current account and club.")
    public QuantumQueue.QuantumReply status(@RequestParam(required = false) UUID jobId) {
        return queue.status(jobId);
    }

    @GetMapping(value = "/api/v1/billing/quantum/extension", produces = "application/zip")
    @ContractErrors({MODULE_DISABLED, NOT_FOUND, FORBIDDEN})
    @Operation(operationId = "quantumExtension", summary = "quantumExtension", description = BillingController.ROLES
            + "Download the provisioned browser-only helper for this club. No local host or credentials.")
    public org.springframework.http.ResponseEntity<byte[]> extension() {
        return org.springframework.http.ResponseEntity.ok().header("Content-Disposition", "attachment; filename=Quantum-Chrome.zip")
                .body(queue.extension());
    }

    @PostMapping("/api/v1/billing/quantum")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @RecentLogin
    @ContractErrors({VALIDATION_ERROR, MODULE_DISABLED, FORBIDDEN, NOT_FOUND, RECENT_LOGIN_REQUIRED})
    @Operation(operationId = "quantumCommand", summary = "quantumCommand", description = BillingController.ROLES
            + "Submit a confirmed accounting step. A new batch needs the originating export ID. No bank submission or settlement.")
    public QuantumQueue.QuantumReply submit(@RequestBody QuantumQueue.QuantumCommand input) {
        access.month("month", input.month());
        return queue.submit(input);
    }
}
