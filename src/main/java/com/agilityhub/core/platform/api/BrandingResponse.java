package com.agilityhub.core.platform.api;

import com.agilityhub.core.platform.application.ClubConfig;
import com.agilityhub.core.platform.domain.Theme;
import java.util.List;

/** Explicit public allowlist: never serialize the persistence Club or resolved parameter map. */
public record BrandingResponse(ClubSummary club, Theme theme, List<String> locales, String defaultLocale,
                               String timeZone, String currency, Country countryProfile, List<String> modules,
                               Signup signup, String status, Legal legal,
                               @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED,
                                       types = {"string", "null"}, description = "S11 R-11-07 (E7-T02): the VAPID public key (base64url) the browser "
                                       + "subscribes with (`PushManager.subscribe`); null when the club has no PUSH module or the product has no key.")
                               String pushPublicKey) {
    /** Without a push key (E0–E6 callers). */
    public static BrandingResponse from(ClubConfig config) { return from(config, null); }
    public static BrandingResponse from(ClubConfig config, String pushPublicKey) {
        var club = config.club(); var profile = config.countryProfile();
        var office = club.legalAddress();
        return new BrandingResponse(new ClubSummary(club.slug(), club.name(), club.city(), blankToNull(club.legalName()), blankToNull(club.taxId()),
                office == null ? null : new LegalAddress(office.street(), office.postalCode(), office.city())), club.theme(), club.locales(), club.defaultLocale(),
                club.timeZone(), club.currency(), new Country(profile.code(), profile.idDocumentTypes(), profile.defaultPhonePrefix()),
                config.modules().stream().map(Enum::name).sorted().toList(), new Signup(Boolean.TRUE.equals(config.get("signup.enabled", Boolean.class)),
                        blankToNull((String) config.parameters().get("signup.publicPhone")),
                        Boolean.TRUE.equals(config.parameters().get("signup.imageConsentReminder")) ? true : null),
                club.status(), new Legal(club.privacyPolicyUrl()),
                pushPublicKey != null && config.modules().contains(com.agilityhub.core.platform.application.Module.PUSH) ? pushPublicKey : null);
    }
    /**
     * S17 §2 «Entrada» (E118 #2, E10-T04): the branding of a product host (the console's `clubsadmin.…`), which has no club:
     * `club.slug` null and the product's name, AgilityHub's theme preset and languages, no module, signup closed, `status`
     * ACTIVE and the platform's privacy policy.
     */
    public static BrandingResponse product(com.agilityhub.core.platform.application.ProductBranding.Values values, Country country, String privacyPolicyUrl) {
        return new BrandingResponse(new ClubSummary(null, values.name(), null, null, null, null), values.theme(), values.locales(), values.defaultLocale(),
                values.timeZone(), values.currency(), country, List.of(), new Signup(false, null, null), "ACTIVE", new Legal(privacyPolicyUrl), null);
    }
    /**
     * R-02-02 (amended 24-09): `legalName` and `taxId` are the club's public business identifiers, which LSSI art. 10 asks
     * the public web to show (the footer); always present, `null` when the club has not set them. E3-T16 (amended 25-09):
     * the footer reads «{legalName} · {taxId} · {city}», with the registered office «{street} · {postalCode} {city}» below.
     */
    public record ClubSummary(@io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED,
                    types = {"string", "null"}, description = "The club's slug; null on a product host (S17 §2 «Entrada»), whose branding is the product's.") String slug, String name,
            @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED,
                    types = {"string", "null"}, description = "The town shown with the club's name: displayCity, else the registered office's town.") String city,
            @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED,
                    types = {"string", "null"}) String legalName,
            @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED,
                    types = {"string", "null"}, description = "Normalized: upper case, without spaces or separators (S02 §3). ES: a 7-digit DNI is stored padded to 8 digits.") String taxId,
            @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED, types = {"object", "null"},
                    description = "The registered office (LSSI art. 10), or null when the club has no street or postal code.") LegalAddress legalAddress) { }
    public record LegalAddress(String street, String postalCode,
            @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED,
                    types = {"string", "null"}) String city) { }
    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value; }
    public record Country(String code, List<String> idDocumentTypes, String phonePrefix) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Signup(boolean enabled,
            @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED) String publicPhone,
            @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED) Boolean imageConsentReminder) { }
    public record Legal(String privacyPolicyUrl) { }
}
