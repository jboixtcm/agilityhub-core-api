package com.agilityhub.core.shared.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The census as S12's invoicing reads and moves it (E8-T02, R-12-01…06, R-12-14, R-12-27), tenant-scoped. `payments` cannot
 * reach `clubs.census.application` (the census's signup flow already calls payments: a context cycle), so the census
 * implements this port. A payment method never carries the IBAN here: only whether the member has an account, its masked
 * form and the mandate; the SEPA writer alone reads the stored account ({@link #sepaAccounts}, E8-T03) and decrypts it
 * (`BankAccountVault`, E43).
 */
public interface BillingCensusAccess {
    /**
     * `type` SEPA_DD · CARD · MANUAL as stored; `bankAccount` = `iban` or `ibanEncrypted` present (a migrated member carries only
     * the encrypted form, E8-T01); `cardInvalid` = `card.invalid` (R-12-22); `channel` the stored manual channel as written.
     * E8-T03: `mandateSignedAt`, the mandate's signature (frozen onto the invoice with `mandateRef`, R-12-12 `DtOfSgntr`).
     */
    record PaymentMethod(String type, boolean bankAccount, String maskedAccount, String holderName, String holderTaxId, String mandateRef,
            String last4, boolean cardInvalid, String channel, Instant mandateSignedAt) { }
    /**
     * E8-T03 (R-12-12, ruling E43): a `SEPA_DD` member's account as stored — `iban` in clear (signup, D10) or `ibanEncrypted`
     * (migrated), nothing else of the method — with the mandate and the holder. Only the SEPA writer reads it, and only to hand it
     * to `BankAccountVault`, the one place the full IBAN leaves the database in clear (the pain.008 file). Never logged or published.
     */
    record SepaAccount(String memberId, Map<String, Object> account, String holderName, String mandateRef, Instant mandateSignedAt) {
        @Override public String toString() { return "SepaAccount[memberId=" + memberId + ", mandateRef=" + mandateRef + "]"; }
    }
    /** A member as billing sees it; `locale` is the member's own (signup) language, null when unknown. */
    record BillingMember(String id, Integer memberNumber, String firstName, String lastName1, String lastName2, String status, String planId,
            LocalDate nextInvoiceDate, LocalDate leaveDate, String familyGroupId, PaymentMethod paymentMethod, String taxId, String locale,
            Instant updatedAt) {
        /** «Laura Serra Puig»: first name and last names, blanks dropped. */
        public String fullName() {
            var name = new StringBuilder();
            for (String part : new String[] {firstName, lastName1, lastName2}) {
                if (part != null && !part.isBlank()) { if (name.length() > 0) { name.append(' '); } name.append(part.strip()); }
            }
            return name.toString();
        }
    }
    /** An `ACTIVE` family group: its holder pays (R-12-04). */
    record FamilyGroup(String id, String holderMemberId, List<String> memberIds) { }

    record Card(String customerId, String paymentMethodId, String last4, String brand, boolean invalid) {
        public boolean usable() { return !invalid && customerId != null && paymentMethodId != null; }
    }
    /** Serialize a plan change with other census decisions in the caller's transaction. */
    String packPlan(String memberId, String dogId);
    String lockPlan(String memberId);
    default void changePlan(String memberId, String planId, String priceId) { changePlan(memberId, planId, priceId, null); }
    /**
     * The plan and price; {@code firstInvoiceDate} (E11-T15 step 1, R-12-06) is written only for a member without
     * `nextInvoiceDate` (a pack member moving to a monthly plan) — a member that has one keeps it. Null = no date to write.
     */
    void changePlan(String memberId, String planId, String priceId, LocalDate firstInvoiceDate);
    /** A moved `nextInvoiceDate` (E146): the stored date before (maybe null) and after. */
    record NextInvoiceDateChange(LocalDate before, LocalDate after) { }
    /**
     * E146 (E11-T15 step 3, S12 R-12-01/06): sets an `ACTIVE` member's `nextInvoiceDate` in the caller's transaction — a census
     * change (version and `updatedAt` move) published as `MemberUpdated{diff}` — and returns the move; empty when the member
     * already had {@code date}. Another club's member is 404, an erased one 409 `MEMBER_ERASED`, a pending readmission's frozen
     * record 409 `INVALID_STATE {reason: READMISSION_PENDING}`, any other non-`ACTIVE` member 409 `INVALID_STATE`.
     */
    Optional<NextInvoiceDateChange> setNextInvoiceDate(String memberId, LocalDate date);
    Optional<Card> card(String memberId);
    void saveCard(String memberId, Card card);
    List<String> invalidateCards(String customerId, String paymentMethodId);
    /** R-12-01: the members of the open club whose status is `ACTIVE` (members inside an inactivity period included). */
    List<BillingMember> activeMembers();
    Optional<BillingMember> member(String memberId);
    /** The `ACTIVE` family groups of the open club. */
    List<FamilyGroup> activeFamilyGroups();
    /** R-12-27: the `ACTIVE` family group {@code memberId} belongs to, if any. */
    Optional<FamilyGroup> familyGroupOf(String memberId);
    /**
     * R-12-06 / R-12-14: moves `nextInvoiceDate` from {@code expected} to {@code next} in the caller's transaction, a census change
     * (version and `updatedAt` move); false when the member's date is no longer {@code expected} (an admin changed it meanwhile).
     */
    boolean moveNextInvoiceDate(String memberId, LocalDate expected, LocalDate next);
    /** R-12-07: the latest change of the given members, of every `ACTIVE` member and of the family groups. */
    Optional<Instant> lastChange(Collection<String> memberIds);
    /** The names of the club's dogs among {@code dogIds} («Classe {data} — {gos}», R-12-25). */
    Map<String, List<String>> activeDogNamesByMember(Collection<String> memberIds);
    Map<String, String> dogNames(Collection<String> dogIds);
    /** E8-T03: the `SEPA_DD` accounts of the open club's {@code memberIds} (a member paying otherwise is absent). See {@link SepaAccount}. */
    Map<String, SepaAccount> sepaAccounts(Collection<String> memberIds);
}
