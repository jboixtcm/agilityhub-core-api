package com.agilityhub.core.identity.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import static com.agilityhub.core.identity.api.IdentityResponses.*;
import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;
import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED;

@Schema(name = "Me", description = "R-01-15 app bootstrap. Membership is absent without club context; features are branding.modules.")
public record MeResponse(@Schema(requiredMode = REQUIRED) MeAccount account,
        @Schema(requiredMode = NOT_REQUIRED) @JsonInclude(JsonInclude.Include.NON_NULL) MembershipSummary membership,
        @Schema(requiredMode = NOT_REQUIRED) @JsonInclude(JsonInclude.Include.NON_NULL) Impersonation impersonation,
        @Schema(requiredMode = REQUIRED) List<String> features,
        @Schema(requiredMode = NOT_REQUIRED, description = "Current member's payment method; absent without BILLING or a member")
        @JsonInclude(JsonInclude.Include.NON_NULL) MemberPaymentMethod paymentMethod,
        @Schema(requiredMode = NOT_REQUIRED, description = "S17 R-17-10: present only with a support access token of the AgilityHub team; "
                + "clubs-admin shows its persistent banner from it")
        @JsonInclude(JsonInclude.Include.NON_NULL) Support support,
        @Schema(requiredMode = NOT_REQUIRED, description = "Active club instructor support assignment for the member app.")
        @JsonInclude(JsonInclude.Include.NON_NULL) Boolean instructorSupport) {
    public MeResponse(MeAccount account, MembershipSummary membership, Impersonation impersonation, List<String> features,
            MemberPaymentMethod paymentMethod, Support support) {
        this(account, membership, impersonation, features, paymentMethod, support, null);
    }
    public MeResponse(MeAccount account, MembershipSummary membership, Impersonation impersonation, List<String> features) {
        this(account, membership, impersonation, features, null, null);
    }
    public MeResponse(MeAccount account, MembershipSummary membership, Impersonation impersonation, List<String> features, MemberPaymentMethod paymentMethod) {
        this(account, membership, impersonation, features, paymentMethod, null);
    }
    @Schema(name = "MeSupport")
    public record Support(@Schema(requiredMode = REQUIRED, description = "The AgilityHub team member who entered the club") String actorName,
            @Schema(requiredMode = REQUIRED, description = "When the support access ends") Instant expiresAt) { }
    @Schema(name = "MePaymentMethod")
    public record MemberPaymentMethod(@Schema(requiredMode = REQUIRED, allowableValues = {"CARD", "SEPA_DD", "MANUAL"}) String type,
            @Schema(requiredMode = NOT_REQUIRED, description = "Present only for CARD; true when the saved card is invalid")
            @JsonInclude(JsonInclude.Include.NON_NULL) Boolean invalid) { }
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MeAccount(@Schema(requiredMode = REQUIRED, format = "uuid") String id,
            @Schema(requiredMode = REQUIRED, format = "email") String email,
            @Schema(requiredMode = REQUIRED) String name,
            @Schema(requiredMode = REQUIRED, allowableValues = {"ca", "es", "en", "fr", "de", "no", "pt"}) String locale,
            @Schema(requiredMode = REQUIRED) Set<PlatformRole> platformRoles,
            @Schema(requiredMode = REQUIRED) boolean hasPassword, @Schema(requiredMode = NOT_REQUIRED) Instant emailVerifiedAt,
            @Schema(requiredMode = REQUIRED) boolean onboardingPending) { }
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MembershipSummary(@Schema(requiredMode = REQUIRED, format = "uuid") String clubId,
            @Schema(requiredMode = REQUIRED) Set<Profile> roles, @Schema(requiredMode = NOT_REQUIRED) Profile activeProfile,
            @Schema(requiredMode = REQUIRED) List<Profile> profiles,
            @Schema(requiredMode = NOT_REQUIRED, format = "uuid") String memberId, @Schema(requiredMode = NOT_REQUIRED, format = "uuid") String instructorId,
            @Schema(requiredMode = NOT_REQUIRED) Profile defaultProfile, @Schema(requiredMode = REQUIRED) boolean rememberProfile,
            @Schema(requiredMode = NOT_REQUIRED, description = "Member.gender; absent when there is no member") Gender gender,
            @Schema(requiredMode = NOT_REQUIRED, format = "uuid") String lastDogForClass,
            @Schema(requiredMode = NOT_REQUIRED, format = "uuid") String lastDogForTraining) { }
    public enum Gender { MALE, FEMALE, OTHER }
    public record Impersonation(@Schema(requiredMode = REQUIRED) String actorName,
            @Schema(requiredMode = REQUIRED, description = "The impersonated member's display name as D10 shows it, first name and last names, for the banner "
                    + "«Estàs veient l'app com {nom}»; not the account's name, which in a family group is another person's (E5-T29)") String memberName,
            @Schema(requiredMode = NOT_REQUIRED, description = "Only booking operations are permitted") @JsonInclude(JsonInclude.Include.NON_NULL) Boolean bookingsOnly) {
        public Impersonation(String actorName, String memberName) { this(actorName, memberName, null); }
    }
}
