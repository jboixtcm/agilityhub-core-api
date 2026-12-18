package com.agilityhub.core.clubs.census.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import com.agilityhub.core.shared.domain.Money;
import static com.agilityhub.core.shared.application.contract.ApiContracts.*;
import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;
import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED;

/** E2 public contracts. Implementations map explicit allowlists into these DTOs. */
public final class CensusResponses {
    private CensusResponses() { }

    @Schema(name = "ListPageMemberListItem")
    public record MemberPage(List<MemberListItem> items, @Schema(minimum = "0") int page, @Schema(minimum = "1") int size, @Schema(minimum = "0") long totalItems, @Schema(minimum = "0") int totalPages, List<Filter> appliedFilters) { }
    @Schema(name = "ListPageDogListItem")
    public record DogPage(List<DogListItem> items, @Schema(minimum = "0") int page, @Schema(minimum = "1") int size, @Schema(minimum = "0") long totalItems, @Schema(minimum = "0") int totalPages, List<Filter> appliedFilters) { }
    public enum Gender { MALE, FEMALE, OTHER }
    public enum Sex { MALE, FEMALE }
    public enum MemberStatus { PENDING, ACTIVE, INACTIVE, LEFT }
    public enum DogStatus { PENDING, ACTIVE, INACTIVE }
    public enum MemberRole { MEMBER, INSTRUCTOR, ADMIN }
    public enum PaymentMethodType { SEPA_DD, CARD, MANUAL }
    public record Address(
            @Schema(requiredMode = REQUIRED) String street,
            @Schema(requiredMode = REQUIRED) String postalCode,
            @Schema(requiredMode = REQUIRED) String city,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String province,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String country) { }
    public record IdDocument(
            @Schema(requiredMode = REQUIRED) String type,
            @Schema(requiredMode = REQUIRED) String number) { }
    public record ContactEmail(
            @Schema(requiredMode = REQUIRED) String email,
            @Schema(requiredMode = REQUIRED) boolean bounced) { }
    public record Phone(
            @Schema(requiredMode = REQUIRED) String prefix,
            @Schema(requiredMode = REQUIRED) String number,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String label) { }
    @Schema(description = "No full IBAN, card credentials or setup intent IDs.")
    public record PaymentMethodView(
            @Schema(requiredMode = REQUIRED) PaymentMethodType type,
            @Schema(requiredMode = NOT_REQUIRED, description = "Present only for CARD; true when the saved card is invalid")
            @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL) Boolean invalid,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String maskedAccount,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String holderName,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String channel) { }
    @Schema(description = "Derived presentation status; includes ERASED under S14.")
    public record DisplayStatus(
            @Schema(requiredMode = REQUIRED) String kind,
            @Schema(requiredMode = REQUIRED) String label,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) LocalDate date) { }
    public record BookingBlock(
            @Schema(requiredMode = REQUIRED) boolean active,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String reason,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) Instant since,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, format = "uuid") String byAccountId) { }
    public record ImageRights(
            @Schema(requiredMode = REQUIRED) boolean granted,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) Instant at,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String version,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, format = "uuid") String byAccountId) { }
    public record PrivacyPolicyConsent(
            @Schema(requiredMode = REQUIRED) Instant acceptedAt,
            @Schema(requiredMode = REQUIRED) String version) { }
    public record MemberConsents(
            @Schema(requiredMode = REQUIRED) PrivacyPolicyConsent privacyPolicy,
            @Schema(requiredMode = REQUIRED) ImageRights imageRights) { }
    /**
     * E3-T16 round 2 (web E3-W08 round 2): this record serializes every property, so an optional one without a value is
     * sent as `null` and declares it (`nullable = true`), like the other records the D2 view and the signup results reach.
     */
    @Schema(description = "ADMIN projection. Payment details are masked. accountMissing means SEPA_DD without an IBAN. An optional property without a value is sent as null.")
    public record Member(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, format = "uuid") String accountId,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) Integer memberNumber,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) IdDocument idDocument,
            @Schema(requiredMode = REQUIRED) String firstName,
            @Schema(requiredMode = REQUIRED) String lastName1,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String lastName2,
            @Schema(requiredMode = REQUIRED) String fullName,
            @Schema(requiredMode = REQUIRED) Gender gender,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, description = "null only for an erased member (S14 R-14-15)") LocalDate birthDate,
            @Schema(requiredMode = REQUIRED) List<ContactEmail> contactEmails,
            @Schema(requiredMode = REQUIRED) List<Phone> phones,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, description = "null only for an erased member (S14 R-14-15)") Address address,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) PaymentMethodView paymentMethod,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String maskedAccount,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, format = "uuid") String planId,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, format = "uuid") String priceId,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) LocalDate nextInvoiceDate,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) MemberConsents consents,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String remarks,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String internalNotes,
            @Schema(requiredMode = REQUIRED) MemberStatus status,
            @Schema(requiredMode = REQUIRED) DisplayStatus displayStatus,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) Instant joinedAt,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) LocalDate leaveDate,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String mergedIntoMemberId,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) Instant mergedAt,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) List<NamedReference> mergedMembers,
            @Schema(requiredMode = REQUIRED) BookingBlock bookingBlock,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, format = "uuid") String familyGroupId,
            @Schema(requiredMode = REQUIRED) List<MemberRole> roles,
            @Schema(requiredMode = REQUIRED) long version,
            @Schema(requiredMode = NOT_REQUIRED) boolean accountMissing,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) Instant erasedAt,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, format = "uuid") String erasureRequestId,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) PlanReference plan,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, format = "uuid") String billedViaMemberId,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, description = "S03 R-03-06b (AUTH-02): the login e-mail of the member's "
                    + "account and its suppression mark; null without an account or after erasure") MemberLogin login) { }
    /** AUTH-02 (S03 R-03-06b): the account's login e-mail on D10 and why mail may not reach it (S11 R-11-08). */
    public record MemberLogin(
            @Schema(requiredMode = REQUIRED, format = "email") String email,
            @Schema(requiredMode = REQUIRED, nullable = true, description = "BOUNCED (hard bounce or invalid address) or COMPLAINED "
                    + "(spam complaint): no system e-mail (sign-in links, recovery, welcome) reaches this address; null: none") LoginEmailStatus emailStatus,
            @Schema(requiredMode = REQUIRED, nullable = true, description = "AUTH-03 (S03 R-03-06b): when the account's last access or "
                    + "recovery e-mail (N-25, N-27) finally failed, after its one retry; null: none, or a later one was accepted by the provider") Instant accessEmailFailedAt) { }
    public enum LoginEmailStatus { BOUNCED, COMPLAINED }
    public record LevelSummary(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String code,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String color) { }
    public record DogSummary(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = NOT_REQUIRED, description = "Short-lived signed dog photo URL") String photoUrl,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, description = "WEB-05: short-lived signed URL of the photo's small rendition (JPEG, longest side 256 px) for list rows; absent or null when there is none (no photo, or one the server cannot reduce, such as WebP): show photoUrl") String photoThumbnailUrl,
            @Schema(requiredMode = NOT_REQUIRED) LevelSummary level) { }
    @Schema(description = "R-03-31: excludes paymentMethod, nextInvoiceDate, consents, internalNotes, booking-block reason and (AUTHZ-02) the postal address; only ACTIVE and PENDING members.")
    public record MemberInstructorView(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = NOT_REQUIRED) Integer memberNumber,
            @Schema(requiredMode = NOT_REQUIRED) String firstName,
            @Schema(requiredMode = NOT_REQUIRED) String lastName1,
            @Schema(requiredMode = NOT_REQUIRED) String lastName2,
            @Schema(requiredMode = REQUIRED) String fullName,
            @Schema(requiredMode = REQUIRED) List<ContactEmail> contactEmails,
            @Schema(requiredMode = REQUIRED) List<Phone> phones,
            @Schema(requiredMode = REQUIRED) MemberStatus status,
            @Schema(requiredMode = REQUIRED) DisplayStatus displayStatus,
            @Schema(requiredMode = REQUIRED) List<DogSummary> dogs,
            @Schema(requiredMode = REQUIRED) boolean bookingBlocked,
            @Schema(requiredMode = REQUIRED) long version) { }
    /**
     * An INSTRUCTOR row of `GET /members` (E5-T22, CONVENCIONS_API §4): {@link MemberInstructorView}'s keys; `fields` makes it
     * sparse, so only `id` is required. `GET /members/{id}` keeps {@link MemberInstructorView} whole.
     */
    @Schema(description = "R-03-31: excludes paymentMethod, nextInvoiceDate, consents, internalNotes, booking-block reason and (AUTHZ-02) the postal address; only ACTIVE and PENDING members.")
    @com.agilityhub.core.shared.application.contract.SparseListItem
    public record MemberInstructorListItem(
            @Schema(format = "uuid") String id, Integer memberNumber, String firstName, String lastName1, String lastName2, String fullName,
            List<ContactEmail> contactEmails, List<Phone> phones, MemberStatus status, DisplayStatus displayStatus,
            List<DogSummary> dogs, boolean bookingBlocked, long version) { }
    public record NamedReference(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String name) { }
    public record ContactSummary(
            @Schema(requiredMode = REQUIRED) List<ContactEmail> emails,
            @Schema(requiredMode = REQUIRED) List<Phone> phones) { }
    @Schema(description = "ADMIN list projection; idDocument and account data are masked. INSTRUCTOR uses MemberInstructorView.")
    @com.agilityhub.core.shared.application.contract.SparseListItem
    public record MemberListItem(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = NOT_REQUIRED) Integer memberNumber,
            @Schema(requiredMode = REQUIRED) String fullName,
            @Schema(requiredMode = REQUIRED) List<DogSummary> dogs,
            @Schema(requiredMode = NOT_REQUIRED) NamedReference plan,
            @Schema(requiredMode = REQUIRED) DisplayStatus displayStatus,
            @Schema(requiredMode = NOT_REQUIRED) ContactSummary contact,
            @Schema(requiredMode = NOT_REQUIRED) PaymentMethodView paymentMethod,
            @Schema(requiredMode = NOT_REQUIRED) LocalDate nextInvoiceDate,
            @Schema(requiredMode = NOT_REQUIRED) NamedReference familyGroup,
            @Schema(requiredMode = NOT_REQUIRED) Boolean familyGroupHolder,
            @Schema(requiredMode = NOT_REQUIRED) Instant joinedAt,
            @Schema(requiredMode = NOT_REQUIRED) LocalDate leaveDate,
            @Schema(requiredMode = REQUIRED) boolean bookingBlocked,
            @Schema(requiredMode = NOT_REQUIRED) ImageRights imageRights,
            @Schema(requiredMode = NOT_REQUIRED) List<MemberRole> roles,
            @Schema(requiredMode = NOT_REQUIRED) String city,
            @Schema(requiredMode = NOT_REQUIRED) String postalCode,
            @Schema(requiredMode = NOT_REQUIRED) List<String> pendingDocuments,
            @Schema(requiredMode = NOT_REQUIRED) Boolean freeTraining,
            @Schema(requiredMode = NOT_REQUIRED, description = "Month and day of birth (MM-DD), without the year") String birthday,
            @Schema(requiredMode = NOT_REQUIRED) LocalDate birthDate,
            @Schema(requiredMode = NOT_REQUIRED, minimum = "0", description = "Completed years on the club's current date") Integer age,
            @Schema(requiredMode = NOT_REQUIRED) Gender gender,
            @Schema(requiredMode = NOT_REQUIRED) String idDocument,
            @Schema(requiredMode = REQUIRED) long version,
            @Schema(requiredMode = NOT_REQUIRED, description = "S04 virtual field; E3-T03 projection") Boolean signupPending,
            @Schema(requiredMode = NOT_REQUIRED) List<DogSummary> pendingDogs,
            @Schema(requiredMode = NOT_REQUIRED) List<com.agilityhub.core.shared.application.contract.SignupWarning> warnings,
            @Schema(requiredMode = NOT_REQUIRED) MemberListSignup signup,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) com.agilityhub.core.clubs.census.domain.LeaveSource leaveSource,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) LocalDate inactivityUntil,
            @Schema(requiredMode = NOT_REQUIRED) Boolean hasPendingRequest) { }
    public record MemberListSignup(@Schema(requiredMode = REQUIRED) Instant submittedAt) { }
    public record License(
            @Schema(requiredMode = REQUIRED, maxLength = 20) String organisation,
            @Schema(requiredMode = REQUIRED, maxLength = 30) String number,
            @Schema(requiredMode = NOT_REQUIRED, maxLength = 30) String grade,
            @Schema(requiredMode = NOT_REQUIRED, maxLength = 10) String category,
            @Schema(requiredMode = NOT_REQUIRED, maxLength = 20) String division) { }
    public record NoteAttachment(
            @Schema(requiredMode = REQUIRED) String id,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = REQUIRED) String mimeType,
            @Schema(requiredMode = REQUIRED) long sizeBytes,
            @Schema(requiredMode = REQUIRED) String url,
            @Schema(requiredMode = REQUIRED) Instant uploadedAt) { }
    public record InstructorNote(
            @Schema(requiredMode = REQUIRED) String text,
            @Schema(requiredMode = REQUIRED) Instant updatedAt,
            @Schema(requiredMode = NOT_REQUIRED) List<NoteAttachment> attachments) { }
    public record PackSummary(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED, description = "Sessions charged to the pack, including manual consumption corrections") int consumed,
            @Schema(requiredMode = REQUIRED) int remaining,
            @Schema(requiredMode = REQUIRED) int total,
            @Schema(requiredMode = NOT_REQUIRED) LocalDate expiresOn) { }
    public record DocumentFile(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = REQUIRED) String url,
            @Schema(requiredMode = REQUIRED) Instant uploadedAt) { }
    public enum DocumentState { PENDING, RECEIVED }
    public record DogDocument(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String type,
            @Schema(requiredMode = REQUIRED) String typeLabel,
            @Schema(requiredMode = REQUIRED) DocumentState state,
            @Schema(requiredMode = REQUIRED) List<DocumentFile> files,
            @Schema(requiredMode = NOT_REQUIRED) Instant lastReminderAt) { }
    @Schema(description = "Backoffice only. Never use this schema for /me dog responses.")
    public record Dog(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED, format = "uuid") String memberId,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = REQUIRED) String breed,
            @Schema(requiredMode = REQUIRED) Sex sex,
            @Schema(requiredMode = REQUIRED) LocalDate birthDate,
            @Schema(requiredMode = NOT_REQUIRED, description = "Absent until the chip is recorded, including dogs added by an administrator.") String chip,
            @Schema(requiredMode = NOT_REQUIRED, maxLength = 80) String handlerName,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, description = "The handler is the member, independently of their customary display name. Null uses the legacy name comparison.") Boolean handlerIsMember,
            @Schema(requiredMode = NOT_REQUIRED) String photoUrl,
            @Schema(requiredMode = NOT_REQUIRED, format = "uuid") String levelId,
            @Schema(requiredMode = NOT_REQUIRED) Instant levelAssignedAt,
            @Schema(requiredMode = NOT_REQUIRED) Boolean freeTrainingOverride,
            @Schema(requiredMode = NOT_REQUIRED) InstructorNote instructorNote,
            @Schema(requiredMode = REQUIRED) List<License> licenses,
            @Schema(requiredMode = REQUIRED) DogStatus status,
            @Schema(requiredMode = REQUIRED) Instant registeredAt,
            @Schema(requiredMode = NOT_REQUIRED) Instant deactivatedAt,
            @Schema(requiredMode = NOT_REQUIRED) String deactivationReason,
            @Schema(requiredMode = REQUIRED) long version) { }
    public record OwnerSummary(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String fullName,
            @Schema(requiredMode = REQUIRED, description = "Member.firstName, a compound one whole («Joan Antoni»): «{guia}» of «{guia} + {gos}» when the dog has no handlerName (S10 R-10-00, E5-T29)") String firstName,
            @Schema(requiredMode = NOT_REQUIRED) Integer memberNumber,
            @Schema(requiredMode = REQUIRED) MemberStatus status) { }
    public record LevelHistoryEntry(
            @Schema(requiredMode = REQUIRED, format = "uuid") String levelId,
            @Schema(requiredMode = REQUIRED) Instant from,
            @Schema(requiredMode = NOT_REQUIRED) Instant to,
            @Schema(requiredMode = NOT_REQUIRED, format = "uuid") String byAccountId) { }
    public enum FreeTrainingSource { LEVEL, MANUAL }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS)
    public record FreeTraining(
            @Schema(requiredMode = REQUIRED) boolean allowed,
            @Schema(requiredMode = REQUIRED) FreeTrainingSource source,
            @Schema(requiredMode = REQUIRED, types = {"boolean", "null"}) Boolean override) { }
    public record TasksSummary(
            @Schema(requiredMode = REQUIRED) int open,
            @Schema(requiredMode = REQUIRED) int completed) { }
    public record TaskItem(@Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String text, @Schema(requiredMode = REQUIRED) Instant createdAt,
            @Schema(requiredMode = REQUIRED) String instructorName, @Schema(requiredMode = REQUIRED) long attachmentsCount,
            @Schema(requiredMode = NOT_REQUIRED) Instant doneAt,
            @Schema(requiredMode = NOT_REQUIRED, description = "INC-53: «feta per {article}{name} el {date}» of screen 13; only on a done task, never an account id") TaskDoneBy doneBy) { }
    /** Who completed a task (S10 §6 `Actor` without `accountId`): the member-safe form screen 13 shows. */
    public enum TaskAuthorRole { MEMBER, INSTRUCTOR, ADMIN }
    public record TaskDoneBy(@Schema(requiredMode = REQUIRED) TaskAuthorRole role, @Schema(requiredMode = REQUIRED) String displayName,
            @Schema(requiredMode = NOT_REQUIRED, description = "Personal article of the member (personArticle)") Gender gender) { }
    public record DogTasks(@Schema(requiredMode = REQUIRED) long open, @Schema(requiredMode = REQUIRED) long completed,
            @Schema(requiredMode = REQUIRED) List<TaskItem> items) { }
    public record PlanReference(@Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = REQUIRED, allowableValues = {"MONTHLY", "PACK", "SINGLE_CLASS"}) String type,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, allowableValues = {"MONTHLY_FEE", "MAINTENANCE"}) String billingMode) { }

    public record DogDetail(
            @Schema(requiredMode = REQUIRED) Dog dog,
            @Schema(requiredMode = REQUIRED) OwnerSummary owner,
            @Schema(requiredMode = NOT_REQUIRED) LevelSummary level,
            @Schema(requiredMode = NOT_REQUIRED) List<LevelHistoryEntry> levelHistory,
            @Schema(requiredMode = NOT_REQUIRED) FreeTraining freeTraining,
            @Schema(requiredMode = REQUIRED) List<DogDocument> documents,
            @Schema(requiredMode = REQUIRED) List<License> licenses,
            @Schema(requiredMode = NOT_REQUIRED) PackSummary pack,
            @Schema(requiredMode = NOT_REQUIRED) TasksSummary tasksSummary,
            @Schema(requiredMode = REQUIRED) long version) { }
    @com.agilityhub.core.shared.application.contract.SparseListItem
    public record DogListItem(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = NOT_REQUIRED, description = "Short-lived signed dog photo URL") String photoUrl,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, description = "WEB-05: short-lived signed URL of the photo's small rendition (JPEG, longest side 256 px) for list rows; absent or null when there is none (no photo, or one the server cannot reduce, such as WebP): show photoUrl") String photoThumbnailUrl,
            @Schema(requiredMode = REQUIRED) String breed,
            @Schema(requiredMode = NOT_REQUIRED) LevelSummary level,
            @Schema(requiredMode = REQUIRED) OwnerSummary owner,
            @Schema(requiredMode = NOT_REQUIRED) String handler,
            @Schema(requiredMode = NOT_REQUIRED, maxLength = 80) String handlerName,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, description = "The handler is the member, independently of their customary display name. Null uses the legacy name comparison.") Boolean handlerIsMember,
            @Schema(requiredMode = NOT_REQUIRED) FreeTraining freeTraining,
            @Schema(requiredMode = REQUIRED) List<License> licenses,
            @Schema(requiredMode = REQUIRED) DisplayStatus displayStatus,
            @Schema(requiredMode = REQUIRED) Sex sex,
            @Schema(requiredMode = REQUIRED) double age,
            @Schema(requiredMode = NOT_REQUIRED) LocalDate birthDate,
            @Schema(requiredMode = NOT_REQUIRED) String chip,
            @Schema(requiredMode = REQUIRED) List<String> pendingDocuments,
            @Schema(requiredMode = NOT_REQUIRED) Instant levelAssignedAt,
            @Schema(requiredMode = NOT_REQUIRED) PackSummary pack,
            @Schema(requiredMode = REQUIRED) Instant registeredAt,
            @Schema(requiredMode = REQUIRED) long version) { }
    public record FamilyDog(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) String levelCode) { }
    public record FamilyMember(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String fullName,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) Integer memberNumber,
            @Schema(requiredMode = REQUIRED) List<FamilyDog> dogs,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) NamedReference plan) { }
    public enum FamilyGroupStatus { ACTIVE, DISSOLVED }
    public record FamilyGroup(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED, format = "uuid") String holderMemberId,
            @Schema(requiredMode = REQUIRED) List<String> memberIds,
            @Schema(requiredMode = REQUIRED) List<FamilyMember> members,
            @Schema(requiredMode = REQUIRED) FamilyGroupStatus status,
            @Schema(requiredMode = REQUIRED) long version) { }
    public record MeFamilyGroup(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) FamilyMember holder,
            @Schema(requiredMode = REQUIRED) List<FamilyMember> members) { }
    public enum MeDogStatus { ACTIVE, PENDING }
    @Schema(description = "Owner/family projection, with no chip, private remarks or internal ownership fields. A PENDING dog "
            + "(own add-dog awaiting validation, S04 R-04-25, E36) carries only id, name, breed, sex, ageYears and status.")
    public record MeDog(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = REQUIRED) String breed,
            @Schema(requiredMode = REQUIRED) Sex sex,
            @Schema(requiredMode = REQUIRED) double ageYears,
            @Schema(requiredMode = REQUIRED) MeDogStatus status,
            @Schema(requiredMode = NOT_REQUIRED) String photoUrl,
            @Schema(requiredMode = NOT_REQUIRED) LevelSummary level,
            @Schema(requiredMode = NOT_REQUIRED) InstructorNote instructorNote,
            @Schema(requiredMode = NOT_REQUIRED) DogTasks tasks,
            @Schema(requiredMode = NOT_REQUIRED, description = "ACTIVE dogs only") List<DogDocument> documents,
            @Schema(requiredMode = NOT_REQUIRED) boolean freeTrainingAllowed,
            @Schema(requiredMode = NOT_REQUIRED, description = "ACTIVE dogs only") List<License> licenses,
            @Schema(requiredMode = NOT_REQUIRED) PackSummary pack) { }
    @Schema(description = "One type of the club's census.dogDocumentTypes catalog (R-03-15), label in the reader's locale (fallback club.defaultLocale, R-03-32).")
    public record DogDocumentType(
            @Schema(requiredMode = REQUIRED, description = "Catalog key; the `type` of POST /me/dogs/{id}/documents") String key,
            @Schema(requiredMode = REQUIRED) String label,
            @Schema(requiredMode = REQUIRED) boolean required) { }
    public record MeDogs(
            @Schema(requiredMode = REQUIRED) List<MeDog> dogs,
            @Schema(requiredMode = REQUIRED) boolean canAddDog,
            @Schema(requiredMode = REQUIRED, description = "The club's document types for «＋ DOC.» (screen 13), in catalog order: a MEMBER cannot read /parameters (S03 §6, 25-09).")
            List<DogDocumentType> documentTypes) { }
    public record MeProfile(
            @Schema(requiredMode = REQUIRED) String idDocumentMasked,
            @Schema(requiredMode = REQUIRED) String firstName,
            @Schema(requiredMode = REQUIRED) String lastName1,
            @Schema(requiredMode = NOT_REQUIRED) String lastName2,
            @Schema(requiredMode = REQUIRED) List<ContactEmail> contactEmails,
            @Schema(requiredMode = REQUIRED) List<Phone> phones,
            @Schema(requiredMode = REQUIRED) Address address,
            @Schema(requiredMode = NOT_REQUIRED) PaymentMethodView paymentMethod,
            @Schema(requiredMode = REQUIRED) long version) { }
    public record OverviewDog(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = NOT_REQUIRED, description = "Short-lived signed dog photo URL") String photoUrl,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true, description = "WEB-05: short-lived signed URL of the photo's small rendition (JPEG, longest side 256 px) for list rows; absent or null when there is none (no photo, or one the server cannot reduce, such as WebP): show photoUrl") String photoThumbnailUrl,
            @Schema(requiredMode = REQUIRED) String breed,
            @Schema(requiredMode = REQUIRED) DogStatus status,
            @Schema(requiredMode = NOT_REQUIRED) LevelSummary level,
            @Schema(requiredMode = NOT_REQUIRED) boolean freeTrainingAllowed,
            @Schema(requiredMode = NOT_REQUIRED) PackSummary pack,
            @Schema(requiredMode = REQUIRED) List<String> pendingDocuments) { }
    public record InvoiceSummary(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) LocalDate date,
            @Schema(requiredMode = REQUIRED) Money amount,
            @Schema(requiredMode = REQUIRED) String status) { }
    public record AuditSummary(
            @Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED) Instant at,
            @Schema(requiredMode = REQUIRED) String action,
            @Schema(requiredMode = REQUIRED) String actorRole,
            @Schema(requiredMode = NOT_REQUIRED) String actorName) { }
    public record NextInvoice(
            @Schema(requiredMode = REQUIRED) LocalDate date,
            @Schema(requiredMode = REQUIRED) Money amount) { }
    @Schema(description = "Cross-vertical notification preference payload remains owned by S11.")
    public record MemberOverview(
            @Schema(requiredMode = REQUIRED) Member member,
            @Schema(requiredMode = NOT_REQUIRED) FamilyGroup familyGroup,
            @Schema(requiredMode = REQUIRED) List<OverviewDog> dogs,
            @Schema(requiredMode = REQUIRED) Map<String, Object> notificationPreferences,
            @Schema(requiredMode = NOT_REQUIRED) @Size(max = 2) List<InvoiceSummary> recentInvoices,
            @Schema(requiredMode = NOT_REQUIRED) long invoicesCount,
            @Schema(requiredMode = REQUIRED) @Size(max = 2) List<AuditSummary> recentAudit,
            @Schema(requiredMode = NOT_REQUIRED) NextInvoice nextInvoice,
            @Schema(requiredMode = NOT_REQUIRED) Map<String, Object> inactivity,
            @Schema(requiredMode = NOT_REQUIRED, nullable = true) LifecycleContracts.PlannedLeave plannedLeave) { }
    public record LevelChangeResult(
            @Schema(requiredMode = REQUIRED) LevelSummary level,
            @Schema(requiredMode = REQUIRED) Instant levelAssignedAt) { }
    public record PhotoResponse(
            @Schema(requiredMode = REQUIRED) String photoUrl) { }
    public record AccessResendResponse(
            @Schema(requiredMode = REQUIRED) String sentTo) { }
    public record RolesResponse(
            @Schema(requiredMode = REQUIRED) List<MemberRole> roles) { }

}
