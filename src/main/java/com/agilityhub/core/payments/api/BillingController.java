package com.agilityhub.core.payments.api;

import com.agilityhub.core.payments.application.BillingContractAccess;
import com.agilityhub.core.payments.application.BillingQueries;
import com.agilityhub.core.payments.application.BillingRunService;
import com.agilityhub.core.payments.application.BillingSimulationService;
import com.agilityhub.core.payments.application.BillingTransactions;
import com.agilityhub.core.payments.application.ports.CardChargingPort;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.platform.application.RequiresModule;
import com.agilityhub.core.shared.application.contract.ApiContracts.ExportAccepted;
import com.agilityhub.core.shared.application.contract.ContractErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.time.YearMonth;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import static com.agilityhub.core.payments.api.BillingContracts.*;
import static com.agilityhub.core.payments.api.BillingRequests.*;
import static com.agilityhub.core.shared.domain.ErrorCode.*;

/**
 * S12 §6 monthly cycle of D6 (R-12-07…14, R-12-26), ADMIN only, module `BILLING`; the impersonation token is refused
 * (`IMPERSONATION_DENIED`) and MEMBER/INSTRUCTOR get 403 (MATRIU «Facturació»). E8-T02 serves the month, the simulation,
 * the run and its rollback; the card charges go to `CardChargingPort` and the
 * accounting export uses S14. Error statuses are CATALEG_ERRORS' (rule 0), whatever S12 §6 writes.
 */
@RestController
@RequiresModule(Module.BILLING)
@PreAuthorize(BillingController.ADMIN)
public class BillingController {
    static final String ADMIN = "hasRole('ADMIN') and principal.claims['imp'] != true";
    static final String ROLES = "Roles: ADMIN (MEMBER, INSTRUCTOR → 403; impersonation → 403 IMPERSONATION_DENIED). BILLING off → 404 MODULE_DISABLED. ";
    static final String STUB = " Contract only; returns 501 NOT_IMPLEMENTED after the tenant, role, module and resource guards (E8-T01). Tenant comes from the JWT.";
    static final String SERVED = " Tenant comes from the JWT; another club's resource → 404.";
    private final BillingContractAccess access; private final BillingQueries queries; private final BillingSimulationService simulations;
    private final BillingRunService runs; private final BillingTransactions transactions; private final CardChargingPort cards;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper;
    private final com.agilityhub.core.shared.application.AccountingExportPort accounting;
    public BillingController(BillingContractAccess access, BillingQueries queries, BillingSimulationService simulations, BillingRunService runs,
            BillingTransactions transactions, CardChargingPort cards, com.fasterxml.jackson.databind.ObjectMapper mapper,
            com.agilityhub.core.shared.application.AccountingExportPort accounting) {
        this.access = access; this.queries = queries; this.simulations = simulations; this.runs = runs; this.transactions = transactions;
        this.cards = cards; this.mapper = mapper; this.accounting = accounting;
    }

    @GetMapping("/api/v1/billing/outstanding-balances")
    @Operation(operationId = "outstandingBalances", summary = "outstandingBalances", description = ROLES + "All periods, grouped by member and currency. Collection in progress is shown separately.")
    public java.util.List<com.agilityhub.core.payments.domain.OutstandingBalance> outstandingBalances() {
        access.tenant();
        return queries.outstandingBalances();
    }

    @GetMapping("/api/v1/billing/periods/{period}")
    @ContractErrors({VALIDATION_ERROR, MODULE_DISABLED})
    @Operation(summary = "billingPeriod", description = ROLES + "D6's month (`?mes=YYYY-MM`): its last simulation (step 1), its live run — else its "
            + "last rolled-back one — with rollbackable and rollbackBlockers computed now (R-12-14), its remittance and the chip counts (all, "
            + "pending = PENDING, remitted = COLLECTING, paid, failed). A month is not a stored resource: every club reads its own, null parts until "
            + "they exist; the simulation carries its comparison with the previous month's run (SEPA-10). period not YYYY-MM → 400 VALIDATION_ERROR." + SERVED,
            responses = @ApiResponse(responseCode = "200", description = "BillingPeriod", useReturnTypeSchema = true))
    public BillingPeriod billingPeriod(@PathVariable @Schema(pattern = BillingContracts.MONTH) String period) {
        access.tenant();
        access.month("period", period);
        var result = queries.period(YearMonth.parse(period));
        return BillingViews.period(result, queries.forecastDogs(result.simulation()));
    }

    @PostMapping("/api/v1/billing/simulations")
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, MODULE_DISABLED, BILLING_BUSY, PRICE_OVERLAP})
    @Operation(summary = "simulateBilling", description = ROLES + "R-12-07 «1 · SIMULA EL MES»: computes R-12-01…05 without writing business data "
            + "(incidents NO_BANK_ACCOUNT, NO_PLAN, NO_PRICE, CARD_INVALID, CURRENCY_MISMATCH, PROVIDER_DISABLED; cash members with their planned "
            + "leave; preview and KPIs) and keeps it as the month's only simulation; RemittanceSimulated. The waiting manual SEPA_DD receipts "
            + "with includeInNextRun (R-12-19) the run will remit are in the preview (with their invoiceId and displayNumber) and the KPIs; one "
            + "whose member has left, no longer pays by SEPA_DD, has no account or signed another mandate since is an incident (NO_BANK_ACCOUNT) "
            + "and is not remitted. A month more than three months ahead "
            + "→ 400 VALIDATION_ERROR (S12 §13). Another simulation, run or rollback holding the club's billing lock → 409 BILLING_BUSY. "
            + "Two prices of one plan and concept valid on the issue date (a legacy twin, INC-68) → 409 PRICE_OVERLAP "
            + "{planId, concept, priceId, conflictingPriceId}: no price is chosen. SEPA-10: comparison holds the total of the previous month's "
            + "live run (previousTotal, null without one), the difference and its percentage, thresholdPercent (billing.totalDifferenceConfirmPercent) "
            + "and secondConfirmationRequired — the difference, up or down, is above the threshold or there is nothing to compare with — which "
            + "D6's generate confirmation uses to ask a second explicit confirmation." + SERVED,
            responses = @ApiResponse(responseCode = "201", description = "BillingSimulation", useReturnTypeSchema = true))
    public BillingSimulation simulateBilling(@Valid @RequestBody SimulationRequest request) {
        access.tenant();
        access.month("period", request.period());
        var result = simulations.simulate(YearMonth.parse(request.period()));
        return BillingViews.simulation(result, queries.forecastDogs(result));
    }

    @PostMapping("/api/v1/billing/runs")
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, MODULE_DISABLED, RUN_EXISTS, SIMULATION_STALE, BILLING_BUSY, IDEMPOTENCY_KEY_REUSED, STALE_VERSION,
            COLLECTION_DATE_TOO_SOON, NO_INVOICES, SEPA_NOT_CONFIGURED, PRICE_OVERLAP})
    @Operation(summary = "createBillingRun", description = ROLES + "R-12-11/12 «2 · GENERA REMESA SEPA (XML)»: one Mongo transaction under the "
            + "club's billing lock (409 BILLING_BUSY) creates the PENDING/COLLECTING invoices numbered {series}-{number:04d} in the members' order "
            + "(last names, first name, member number), one Collection each, the remittance (pain.008 written and validated before the commit), "
            + "advances the included members' nextInvoiceDate, marks the PendingCharges; InvoiceIssued per invoice, InvoiceCollecting (SEPA), "
            + "RemittanceGenerated, BillingRunCreated, one REMITTANCE_GENERATED audit entry with details.invoiceIds. One live run per month (409 "
            + "RUN_EXISTS); the simulation must be the month's, made after the last change of the members, family groups, plans, prices, "
            + "billing.* parameters and the club's configuration, with the same unbilled PendingCharges and waiting includeInNextRun receipts "
            + "(409 SIMULATION_STALE; another club's or an unknown one → 404). Members with an incident are skipped (skipped[]), and so are the "
            + "waiting receipts the simulation listed as incidents (they stay PENDING); the others join the remittance. "
            + "collectionDate (SEPA only) defaults to billing.sepa.collectionDayOfMonth of the billed month (0 = its last day), moved to the next "
            + "TARGET business day when that day is not one (a weekend, 1 January, Good Friday, Easter Monday, 1 May, 25 or 26 December; SEPA-05). A "
            + "date the admin chooses must be a TARGET business day → otherwise 400 VALIDATION_ERROR {field: collectionDate, fieldErrors: [{field: "
            + "collectionDate, code: NOT_BUSINESS_DAY}], nextBusinessDay}. The date must leave billing.sepa.leadBusinessDays TARGET days after presentation (rolled to the next TARGET day) → otherwise 422 "
            + "COLLECTION_DATE_TOO_SOON {requested, earliest} (earliest is a business day). Nothing to bill → 422 NO_INVOICES; SEPA "
            + "members without a SEPA writer → 422 SEPA_NOT_CONFIGURED (until E8-T03). Two prices of one plan and concept valid on the issue "
            + "date (INC-68) → 409 PRICE_OVERLAP {planId, concept, priceId, conflictingPriceId}, nothing written. The same Idempotency-Key "
            + "answers the same run. D6 calls it after its confirmation, and after a second explicit one when the simulation's "
            + "comparison.secondConfirmationRequired (SEPA-10); the request does not carry either." + SERVED,
            responses = @ApiResponse(responseCode = "201", description = "BillingRunResult", useReturnTypeSchema = true))
    public BillingRunResult createBillingRun(@Valid @RequestBody BillingRunRequest request,
            @RequestHeader("Idempotency-Key") @Schema(format = "uuid") UUID idempotencyKey) {
        access.month("period", request.period());
        access.simulation(request.simulationId());
        var period = YearMonth.parse(request.period());
        var outcome = runs.locked(() -> transactions.keyed(201, () -> runs.generate(period, request.simulationId(), request.collectionDate()),
                result -> json(BillingViews.runResult(result))));
        return BillingViews.runResult(outcome);
    }

    @GetMapping("/api/v1/billing/runs/{id}")
    @ContractErrors({NOT_FOUND, MODULE_DISABLED})
    @Operation(summary = "billingRun", description = ROLES + "A run with rollbackable and rollbackBlockers computed now (R-12-14)." + SERVED,
            responses = @ApiResponse(responseCode = "200", description = "BillingRun", useReturnTypeSchema = true))
    public BillingRun billingRun(@PathVariable String id) {
        access.run(id);
        return BillingViews.run(queries.run(id));
    }

    @PostMapping("/api/v1/billing/runs/{id}/card-charges")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @ContractErrors({NOT_FOUND, MODULE_DISABLED, INVALID_STATE, IDEMPOTENCY_KEY_REUSED, PAYMENT_PROVIDER_NOT_ENABLED, PROVIDER_CONFIG_INVALID, RATE_LIMITED})
    @Operation(summary = "chargeRunCards", description = ROLES + "R-12-13 [COBRA LES TARGETES]: an off-session PaymentIntent per CARD invoice of the "
            + "run (idempotencyKey = invoiceId, batches of 25), Collection SUBMITTED, invoice COLLECTING; run CHARGING until every Stripe collection "
            + "is resolved by webhook. An invoice without a valid card → FAILED{NO_PAYMENT_METHOD} + N-35, listed in skipped. CARD_CHARGES_STARTED "
            + "audit. A run must be GENERATED or CHARGING; any other state → 409 INVALID_STATE. Already submitted invoices are not charged again. "
            + "STRIPE not enabled → 422 PAYMENT_PROVIDER_NOT_ENABLED." + SERVED,
            responses = @ApiResponse(responseCode = "202", description = "CardChargesResult", useReturnTypeSchema = true))
    public CardChargesResult chargeRunCards(@PathVariable String id, @RequestHeader("Idempotency-Key") @Schema(format = "uuid") UUID idempotencyKey) {
        access.run(id);
        var result = cards.chargeRun(id);
        return transactions.keyed(202, () -> new CardChargesResult(result.submitted(), result.skipped().stream()
                .map(skip -> new CardChargeSkip(skip.invoiceId(), skip.reason())).toList()), this::json);
    }

    @PostMapping("/api/v1/billing/runs/{id}/rollback")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, MODULE_DISABLED, RUN_NOT_ROLLBACKABLE, BILLING_BUSY, IDEMPOTENCY_KEY_REUSED, STALE_VERSION})
    @Operation(summary = "rollbackBillingRun", description = ROLES + "R-12-14 [Retrocedeix la remesa] with the typed confirmation (exactly "
            + "RETROCEDIR, or FITXER_NO_ENVIAT for a file that never reached the bank — E156: it lifts only COLLECTION_DATE_PASSED; anything "
            + "else → 400 VALIDATION_ERROR; the audit entry records the word): one transaction under the billing lock — every invoice of the run rolled back (the "
            + "live ones CANCELLED{ROLLBACK}; one the admin cancelled meanwhile keeps its reason), a new FAILED{ROLLBACK} "
            + "collection each, remittance ROLLED_BACK (file kept), the numbering given back, each member's nextInvoiceDate restored, "
            + "PendingCharge.invoiceId cleared; RemittanceRolledBack, InvoiceCancelled each, one REMITTANCE_ROLLED_BACK audit entry. The month can "
            + "then be simulated and generated again with the same numbers. Not allowed → 409 RUN_NOT_ROLLBACKABLE {reasons[]: REMITTANCE_SUBMITTED · "
            + "COLLECTION_SUBMITTED · INVOICE_PAID · MANUAL_INVOICE_AFTER (an invoice numbered after the run) · COLLECTION_DATE_PASSED (a GENERATED "
            + "remittance on or after its collection date, club-local; with FITXER_NO_ENVIAT it is not listed)}; a run already rolled back → 409 "
            + "RUN_NOT_ROLLBACKABLE {reasons: []}." + SERVED,
            responses = @ApiResponse(responseCode = "200", description = "RollbackResult", useReturnTypeSchema = true))
    public RollbackResult rollbackBillingRun(@PathVariable String id, @Valid @RequestBody RollbackRequest request,
            @RequestHeader("Idempotency-Key") @Schema(format = "uuid") UUID idempotencyKey) {
        access.run(id);
        var outcome = runs.locked(() -> transactions.keyed(200, () -> runs.rollback(id, request.reason(), request.confirmation()),
                result -> json(new RollbackResult(result.cancelledInvoices(), result.restoredMembers()))));
        return new RollbackResult(outcome.cancelledInvoices(), outcome.restoredMembers());
    }

    private byte[] json(Object body) {
        try { return mapper.writeValueAsBytes(body); }
        catch (com.fasterxml.jackson.core.JsonProcessingException failure) { throw new IllegalStateException(failure); }
    }

    @com.agilityhub.core.shared.application.SupportRestricted
    @com.agilityhub.core.shared.application.RecentLogin
    @GetMapping("/api/v1/billing/exports")
    @ContractErrors({VALIDATION_ERROR, MODULE_DISABLED, EXPORT_TOO_LARGE, EXPORT_LIMIT, RATE_LIMITED})
    @Operation(summary = "exportAccounting", description = ROLES + "R-12-26 «Exporta per a comptabilitat» (S14 engine, listKey = accounting): one row "
            + "per invoice line (number, date, month, member number, name, holder's tax id, concept, base, tax %, tax, total, method, status, "
            + "collection date, remittance, mandate or PaymentIntent reference, then — SEPA-09 — the status of the receipt's last collection "
            + "attempt and its return date failedAt), UTF-8 with BOM, `;`, decimals per the admin's locale. 200 file "
            + "or 202 ExportAccepted for a large one; DATA_EXPORTED audit. format defaults to billing.accountingExportFormat." + SERVED,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Export file", headers = {@Header(name = "Content-Disposition", schema = @Schema(type = "string")),
                            @Header(name = "X-Accounting-Export-Id", schema = @Schema(type = "string", format = "uuid"))},
                            content = {@Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")),
                                    @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", schema = @Schema(type = "string", format = "binary"))}),
                    @ApiResponse(responseCode = "202", description = "Queued export", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ExportAccepted.class)))})
    public org.springframework.http.ResponseEntity<byte[]> exportAccounting(@RequestParam @Schema(pattern = BillingContracts.MONTH) String period,
            @RequestParam(required = false) @Schema(allowableValues = {"csv", "xlsx"}) String format) {
        access.tenant();
        access.month("period", period);
        access.oneOf("format", format, "csv", "xlsx");
        var result = accounting.export(period, format);
        if (result.content() == null) {
            return org.springframework.http.ResponseEntity.accepted().contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .body(json(new ExportAccepted(result.jobId(), "/api/v1/exports/" + result.jobId())));
        }
        return org.springframework.http.ResponseEntity.ok().header("X-Accounting-Export-Id", result.jobId())
                .contentType(org.springframework.http.MediaType.parseMediaType(result.contentType()))
                .header("Content-Disposition", org.springframework.http.ContentDisposition.attachment().filename(result.fileName()).build().toString())
                .body(result.content());
    }
}
