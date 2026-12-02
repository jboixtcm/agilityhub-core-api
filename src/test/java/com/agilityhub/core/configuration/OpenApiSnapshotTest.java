package com.agilityhub.core.configuration;

import com.agilityhub.core.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"management.server.port=0", "shared.scheduling.enabled=false"})
@AutoConfigureMockMvc
class OpenApiSnapshotTest extends AbstractIntegrationTest {
    /** S15 §6 routes whose codes never map to 422, so the generic 422 is left out (`@ContractErrors(omit = 422)`). */
    static final List<String> JOB_ROUTES = List.of("/api/v1/jobs", "/api/v1/jobs/{name}/runs", "/api/v1/jobs/{name}/runs/{runId}",
            "/api/v1/jobs/{name}/trigger", "/api/v1/jobs/{name}/switch", "/api/v1/platform/clubs/{clubId}/jobs/{name}/trigger");
    @LocalServerPort int port;
    @Autowired ObjectMapper mapper;
    @Autowired MockMvc mvc;

    @Test void T_13_22_T_14_29_lifecycleMenuFieldsHaveReadOnlyBooleanAndInt32Contracts() throws Exception {
        var document = mapper.readTree(mvc.perform(get("/api/v1/openapi.json")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var schemas = document.at("/components/schemas");
        assertThat(schemas.at("/SavedView/properties/system/type").asText()).isEqualTo("boolean");
        assertThat(schemas.at("/SavedView/properties/system/readOnly").asBoolean()).isTrue();
        assertThat(strings(schemas.at("/SavedView/required"))).contains("system");
        for (String input : List.of("SavedViewCreate", "SavedViewUpdate")) {
            assertThat(schemas.path(input).path("properties").has("system")).isFalse();
        }
        for (String field : List.of("pendingInactivityRequests", "pendingLeaveRequests")) {
            assertThat(schemas.at("/DashboardCounters/properties/" + field + "/type").asText()).isEqualTo("integer");
            assertThat(schemas.at("/DashboardCounters/properties/" + field + "/format").asText()).isEqualTo("int32");
            assertThat(strings(schemas.at("/DashboardCounters/required"))).contains(field);
        }
    }

    @Test void T_05_CP_01_clubPagesPublishTypedVersionedContracts() throws Exception {
        var document = mapper.readTree(mvc.perform(get("/api/v1/openapi.json")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var schema = document.at("/components/schemas/ClubPage");
        assertThat(names(schema.path("properties"))).contains("key", "title", "body", "version", "publishedAt", "active", "lastChange", "history");
        assertThat(strings(schema.path("required"))).contains("key", "title", "body", "version", "publishedAt", "active", "lastChange").doesNotContain("history");
        assertThat(strings(document.at("/components/schemas/ClubPagePatch/required"))).containsExactly("version");
        var publicRoute = document.path("paths").path("/api/v1/public/{clubSlug}/pages/{key}").path("get");
        assertThat(publicRoute.at("/security/0/clubApiKey").isArray()).isTrue();
        assertThat(publicRoute.path("parameters").findValuesAsText("name")).contains("X-Api-Key", "Accept-Language");
        assertThat(document.path("paths").path("/api/v1/club-pages").path("post").path("responses").has("201")).isTrue();
        assertThat(document.path("paths").path("/api/v1/club-pages/{key}").path("patch").path("responses").has("409")).isTrue();
    }

    /** E5-T13 (review E5-T09 #8): the S15 process routes publish no bare 422 (JOB_UNKNOWN moved to 404); the codes they have stay. */
    @Test void T_15_09_jobRoutesPublishNo422ThatNoCodeMapsTo() throws Exception {
        var document = mapper.readTree(mvc.perform(get("/api/v1/openapi.json")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        int operations = 0;
        for (String route : JOB_ROUTES) {
            for (var operation : document.path("paths").path(route)) {
                operations++;
                assertThat(names(operation.path("responses"))).as(route).doesNotContain("422").contains("400", "403", "404", "409", "429", "500");
            }
        }
        assertThat(operations).isEqualTo(6);
        // INC-53 point 11 (E11-T02): the trigger declares its optional Idempotency-Key, and with it IDEMPOTENCY_KEY_REUSED.
        // PRIV-02: and SIMULATION_STALE, a manual retention sweep without its confirmed dry run.
        assertThat(document.at("/paths/~1api~1v1~1jobs~1{name}~1trigger/post/responses/409/description").asText())
                .isEqualTo("JOB_ALREADY_RUNNING, SIMULATION_STALE, IDEMPOTENCY_KEY_REUSED, STALE_VERSION");
        assertThat(document.at("/paths/~1api~1v1~1jobs~1{name}~1runs/get/responses/404/description").asText()).isEqualTo("JOB_UNKNOWN, MODULE_DISABLED");
    }

    /**
     * E11-T02 round 2 (review #4): INC-47 lets every keyed write answer `409 STALE_VERSION`, so every route that declares
     * `Idempotency-Key` references the one shared response, with its own codes and STALE_VERSION; no other route does. INC-43
     * lets the local downloads answer byte ranges: the public activity file, the only one in the contract, declares 200, 206
     * (Content-Range) and a bodiless 416.
     */
    @Test void INC_47_INC_43_keyedRoutesShareTheStaleVersionConflictAndDownloadsDeclareTheirRanges() throws Exception {
        var document = mapper.readTree(mvc.perform(get("/api/v1/openapi.json")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var component = document.at("/components/responses/StaleVersion");
        assertThat(component.path("description").asText()).startsWith("STALE_VERSION");
        assertThat(component.at("/content/application~1json/schema/$ref").asText()).isEqualTo("#/components/schemas/ApiError");
        int keyed = 0;
        for (var path : (Iterable<java.util.Map.Entry<String, JsonNode>>) document.path("paths")::fields) {
            for (var operation : (Iterable<java.util.Map.Entry<String, JsonNode>>) path.getValue()::fields) {
                var conflict = operation.getValue().at("/responses/409");
                String route = operation.getKey() + " " + path.getKey();
                if (operation.getValue().path("parameters").findValuesAsText("name").contains("Idempotency-Key")) {
                    keyed++;
                    assertThat(conflict.path("$ref").asText()).as(route).isEqualTo("#/components/responses/StaleVersion");
                    assertThat(List.of(conflict.path("description").asText().split(", "))).as(route).contains("STALE_VERSION").doesNotHaveDuplicates()
                            .allMatch(code -> com.agilityhub.core.shared.domain.ErrorCode.valueOf(code).httpStatus() == 409);
                    assertThat(conflict.has("content")).as(route).isFalse();
                } else {
                    assertThat(conflict.has("$ref")).as(route).isFalse();
                }
            }
        }
        assertThat(keyed).isGreaterThan(60);
        // A keyed route keeps its own 409 codes next to STALE_VERSION (PRIV-02: SIMULATION_STALE among them).
        assertThat(document.at("/paths/~1api~1v1~1jobs~1{name}~1trigger/post/responses/409/description").asText())
                .isEqualTo("JOB_ALREADY_RUNNING, SIMULATION_STALE, IDEMPOTENCY_KEY_REUSED, STALE_VERSION");
        var file = document.at("/paths/~1api~1v1~1public~1{clubSlug}~1activities~1{slug}~1files~1{fileId}/get/responses");
        assertThat(names(file)).contains("200", "206", "302", "416");
        assertThat(file.at("/206/headers/Content-Range").isMissingNode()).isFalse();
        assertThat(strings(file.at("/206/headers/Accept-Ranges/schema/enum"))).containsExactly("bytes");
        assertThat(file.at("/206/content/application~1octet-stream/schema/format").asText()).isEqualTo("binary");
        assertThat(file.at("/416/headers/Content-Range/description").asText()).isEqualTo("bytes */size");
        assertThat(file.path("416").has("content")).isFalse();
    }

    @Test void T_14_13_auditReadAndExportSchemasRetainTypedUniversalContracts() throws Exception {
        var document = mapper.readTree(mvc.perform(get("/api/v1/openapi.json")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var paths = document.path("paths");
        assertThat(strings(document.at("/components/schemas/LastChange/type"))).containsExactlyInAnyOrder("object", "null");
        for (String path : List.of("/api/v1/audit-entries", "/api/v1/members/{id}/audit-entries")) {
            assertThat(paths.path(path).at("/get/responses/200/content/application~1json/schema/$ref").asText()).endsWith("/ListPageAuditEntryListItem");
            assertThat(paths.path(path).path("get").path("parameters").findValuesAsText("name")).contains("filter", "q", "sort", "fields");
        }
        assertThat(paths.path("/api/v1/audit-entries").path("get").path("x-exportable").asBoolean()).isTrue();
        assertThat(paths.path("/api/v1/audit-entries/{id}").at("/get/responses/200/content/application~1json/schema/$ref").asText()).endsWith("/AuditEntry");
        assertThat(names(document.at("/components/schemas/AuditEntryListItem/properties"))).contains("changes", "details", "impersonatedMemberId");
        assertThat(strings(document.at("/components/schemas/AuditAction/enum"))).contains("ONBOARDING_COMPLETED");
        for (String method : List.of("get", "post")) {
            assertThat(names(paths.path("/api/v1/audit-entries/export").path(method).path("responses"))).contains("200", "202", "403", "422");
        }
    }

    @Test void E0_T12_downloadAndWriteStableOpenApi31Contract() throws Exception {
        var client = HttpClient.newHttpClient();
        var response = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/openapi.json"))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        var document = mapper.readTree(response.body());
        assertThat(document.path("openapi").asText()).isEqualTo("3.1.0");
        assertThat(document.at("/info/title").asText()).isEqualTo("AgilityHub Core API");
        assertThat(document.path("servers").findValuesAsText("url"))
                .containsExactly("https://core.agilitydoghub.com", "http://localhost:8080");
        assertThat(document.at("/components/securitySchemes/bearer/type").asText()).isEqualTo("http");
        assertThat(document.at("/components/securitySchemes/bearer/scheme").asText()).isEqualTo("bearer");
        assertThat(document.at("/components/securitySchemes/bearer/bearerFormat").asText()).isEqualTo("JWT");
        assertThat(document.at("/security/0/bearer").isArray()).isTrue();
        assertThat(names(document.path("paths"))).contains("/api/v1/branding", "/api/v1/me", "/api/v1/health",
                "/oauth2/token", "/api/v1/manifest.webmanifest", "/oauth2/jwks", "/.well-known/jwks.json")
                .noneMatch(path -> path.startsWith("/actuator") || path.contains("openapi") || path.contains("api-docs"));
        var error = document.at("/components/schemas/ApiError");
        assertThat(names(error.path("properties"))).containsExactlyInAnyOrder("code", "message", "details", "traceId");
        assertThat(strings(error.path("required"))).containsExactlyInAnyOrder("code", "message", "traceId");
        assertThat(error.at("/properties/details/additionalProperties").asBoolean()).isTrue();
        document.path("paths").fields().forEachRemaining(path -> path.getValue().forEach(operation -> {
            assertThat(strings(operation.path("tags"))).hasSize(1).noneMatch(tag -> tag.endsWith("-controller"));
            assertThat(names(operation.path("responses"))).contains("400", "403", "404", "429", "500", "4XX", "5XX");
            if (!path.getKey().equals("/internal/domains/allowed")) { assertThat(names(operation.path("responses"))).contains("401", "409"); }
            // E5-T13 (review E5-T09 #8): only the S15 process routes leave out a 422 that none of their codes maps to.
            if (!JOB_ROUTES.contains(path.getKey()) && !path.getKey().equals("/internal/domains/allowed")) { assertThat(names(operation.path("responses"))).contains("422"); }
            assertThat(names(operation.path("responses"))).anyMatch(code -> code.matches("[23][0-9]{2}"));
            operation.path("responses").fields().forEachRemaining(entry -> {
                // E5-T27 step 5 (INC-01, A7-07): the health's 503 is its own envelope, asserted below.
                // E11-T02 round 2: a keyed route's 409 is the shared component (its ApiError asserted in the INC-47 test), and a
                // download's 416 has no body.
                boolean shared = entry.getValue().has("$ref") || entry.getKey().equals("416");
                if (!shared && entry.getKey().matches("[45](?:[0-9]{2}|XX)") && !(path.getKey().equals("/api/v1/health") && entry.getKey().equals("503"))) {
                    assertThat(names(entry.getValue().path("content"))).containsExactly("application/json");
                    assertThat(entry.getValue().at("/content/application~1json/schema/$ref").asText())
                            .isEqualTo("#/components/schemas/ApiError");
                }
            });
        }));
        var health = document.at("/paths/~1api~1v1~1health/get/responses");
        assertThat(health.at("/200/content/application~1json/schema/$ref").asText()).isEqualTo("#/components/schemas/HealthResponse");
        assertThat(health.at("/503/content/application~1json/schema/$ref").asText()).as("503 DOWN keeps the health envelope").isEqualTo("#/components/schemas/HealthResponse");
        assertThat(strings(document.at("/components/schemas/HealthResponse/properties/status/enum"))).containsExactly("UP", "DOWN");
        for (String path : List.of("/api/v1/health", "/api/v1/branding", "/api/v1/manifest.webmanifest", "/oauth2/jwks", "/.well-known/jwks.json")) {
            assertThat(document.path("paths").path(path).path("get").path("security")).isEmpty();
            assertThat(document.path("paths").path(path).path("get").has("security")).isTrue();
        }
        for (String path : List.of("/api/v1/branding", "/api/v1/manifest.webmanifest")) {
            assertThat(document.path("paths").path(path).path("get").at("/responses/304/content")).isEmpty();
        }
        var me = document.path("paths").path("/api/v1/me").path("get");
        assertThat(me.has("security") ? me.path("security") : document.path("security")).isNotEmpty();
        var token = document.path("paths").path("/oauth2/token").path("post");
        assertThat(token.path("security")).isEmpty();
        assertThat(token.at("/requestBody/content/application~1x-www-form-urlencoded/schema/$ref").asText())
                .isEqualTo("#/components/schemas/TokenRequest");
        assertThat(strings(document.at("/components/schemas/TokenResponse/required")))
                .containsExactlyInAnyOrder("access_token", "token_type", "expires_in", "scope");
        assertIdentityContract(document);
        assertCensusContract(document);
        assertReferencesResolve(document, document);
        var second = mvc.perform(get("/api/v1/openapi.json").header("Host", "unregistered.example.test")
                        .header("X-Forwarded-Host", "untrusted.example.test").header("Accept-Language", "es"))
                .andExpect(status().isOk()).andReturn().getResponse();
        String snapshot = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(sorted(document)) + "\n";
        assertThat(sorted(mapper.readTree(second.getContentAsString()))).isEqualTo(sorted(document));
        // The API has a fixed contract version and servers, so no build times or random ports need stripping.
        assertThat(snapshot).doesNotContain("localhost:" + port, "Generated server url", "x-generated-at");
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target/openapi.json"), snapshot);
        if (!Boolean.getBoolean("openapi.snapshot.update")) {
            assertThat(snapshot).as("Regenerate the committed contract with bin/openapi-snapshot")
                    .isEqualTo(Files.readString(Path.of("docs/openapi/openapi.json")));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"MEMBER", "INSTRUCTOR", "ADMIN", "AGILITYHUB_ADMIN"})
    void E0_T12_documentationIsGlobalForEveryRoleWithoutATenantClaim(String role) throws Exception {
        mvc.perform(get("/api/v1/openapi.json").header("Host", "another-club.example.test")
                        .with(jwt().authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + role))))
                .andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
    }

    private void assertCensusContract(JsonNode document) {
        var schemas = document.at("/components/schemas");
        assertThat(schemas.at("/DogPatch/properties/handlerName/maxLength").asInt()).isEqualTo(80);
        assertThat(names(schemas.at("/DogListItem/properties"))).contains("handlerName");
        assertThat(schemas.at("/License/properties/category/maxLength").asInt()).isEqualTo(10);
        assertThat(schemas.at("/License/properties/division/maxLength").asInt()).isEqualTo(20);
        assertThat(names(schemas.at("/LevelChangeResult/properties"))).containsExactlyInAnyOrder("level", "levelAssignedAt");
        assertThat(names(schemas.at("/Member/properties"))).doesNotContain("billingMode");
        assertThat(names(schemas.at("/PlanReference/properties"))).contains("billingMode");
        assertThat(names(schemas.at("/DogTasks/properties"))).containsExactlyInAnyOrder("open", "completed", "items");
        assertThat(schemas.at("/MeDog/properties/tasks/$ref").asText()).isEqualTo("#/components/schemas/DogTasks");
        assertThat(strings(schemas.at("/MeProfilePatch/required"))).containsExactly("version");
        document.path("paths").fields().forEachRemaining(path -> {
            String name = path.getKey();
            if (!(name.startsWith("/api/v1/members/") || name.startsWith("/api/v1/dogs/") || name.startsWith("/api/v1/me/dogs/")
                    || name.equals("/api/v1/me/profile") || name.startsWith("/api/v1/family-groups"))) { return; }
            if (name.contains("/erasure") || name.contains("/export") || name.contains("/data-export")) { return; }
            path.getValue().fields().forEachRemaining(method -> {
                if (!List.of("patch", "put", "post", "delete").contains(method.getKey()) || (name.equals("/api/v1/me/profile") && method.getKey().equals("put"))) { return; }
                assertThat(method.getValue().at("/responses/409").toString()).as(method.getKey() + " " + name).contains("MEMBER_ERASED");
            });
        });
    }

    private void assertIdentityContract(JsonNode document) {
        var expected = java.util.Map.ofEntries(
                java.util.Map.entry("/oauth2/token", List.of("post")),
                java.util.Map.entry("/.well-known/openid-configuration", List.of("get")),
                java.util.Map.entry("/.well-known/jwks.json", List.of("get")),
                java.util.Map.entry("/oauth2/authorize", List.of("get")),
                java.util.Map.entry("/oauth2/revoke", List.of("post")),
                java.util.Map.entry("/oauth2/userinfo", List.of("get")),
                java.util.Map.entry("/connect/logout", List.of("get")),
                java.util.Map.entry("/api/v1/auth/magic-link", List.of("post")),
                java.util.Map.entry("/api/v1/auth/handoff", List.of("post")),
                java.util.Map.entry("/api/v1/me", List.of("get", "patch")),
                java.util.Map.entry("/api/v1/me/password", List.of("put")),
                java.util.Map.entry("/api/v1/me/profile", List.of("put")),
                java.util.Map.entry("/api/v1/me/sessions", List.of("get")),
                java.util.Map.entry("/api/v1/me/sessions/{id}", List.of("delete")),
                java.util.Map.entry("/api/v1/me/onboarding", List.of("get", "put")),
                java.util.Map.entry("/api/v1/me/onboarding/postpone", List.of("post")),
                java.util.Map.entry("/api/v1/members/{id}/impersonation-token", List.of("post")),
                java.util.Map.entry("/api/v1/platform/accounts", List.of("post")),
                java.util.Map.entry("/api/v1/accounts/{id}/password", List.of("put")));
        var publicPaths = java.util.Set.of("/oauth2/token", "/.well-known/openid-configuration",
                "/.well-known/jwks.json", "/oauth2/authorize", "/connect/logout", "/api/v1/auth/magic-link");
        expected.forEach((path, methods) -> {
            assertThat(names(document.path("paths").path(path))).as(path).containsExactlyInAnyOrderElementsOf(
                    path.equals("/api/v1/me/profile") ? List.of("get", "put", "patch") : methods);
            methods.forEach(method -> {
                var operation = document.path("paths").path(path).path(method);
                assertThat(operation.path("summary").asText()).isNotBlank();
                assertThat(operation.path("description").asText()).isNotBlank();
                assertThat(strings(operation.path("tags"))).containsExactly("identity");
                var security = operation.has("security") ? operation.path("security") : document.path("security");
                assertThat(security.isEmpty()).as(path + " security").isEqualTo(publicPaths.contains(path));
                assertThat(operation.at("/responses/501/content/application~1json/schema/$ref").asText())
                        .isEqualTo("#/components/schemas/ApiError");
                assertThat(operation.path("parameters").findValuesAsText("name")).doesNotContain("clubId");
            });
        });
        assertThat(names(document.at("/components/schemas"))).contains("Me", "TokenResponse", "Profile", "Session",
                "OnboardingState", "OnboardingField", "RequiredConsent", "HandoffResponse", "ImpersonationTokenResponse", "PlatformAccountRequest");
        assertThat(document.path("paths").has("/auth/magic-link")).isFalse();
        assertThat(names(document.at("/components/schemas/Me/properties")))
                .containsExactlyInAnyOrder("account", "membership", "impersonation", "features", "paymentMethod", "support", "instructorSupport");
        // S17 R-17-10 (E10-T04): only a support access token's /me carries the banner's block.
        assertThat(document.at("/components/schemas/Me/properties/support/$ref").asText()).isEqualTo("#/components/schemas/MeSupport");
        assertThat(strings(document.at("/components/schemas/Me/required"))).doesNotContain("support");
        assertThat(document.at("/components/schemas/Me/properties/paymentMethod/$ref").asText()).isEqualTo("#/components/schemas/MePaymentMethod");
        assertThat(strings(document.at("/components/schemas/Me/required"))).doesNotContain("paymentMethod");
        assertThat(names(document.at("/components/schemas/MePaymentMethod/properties"))).containsExactlyInAnyOrder("type", "invalid");
        for (String schema : List.of("MePaymentMethod", "PaymentMethodView")) {
            assertThat(document.at("/components/schemas/" + schema + "/properties/invalid/type").asText()).isEqualTo("boolean");
            assertThat(strings(document.at("/components/schemas/" + schema + "/required"))).doesNotContain("invalid");
        }
        assertThat(document.at("/components/schemas/Me/properties/account/$ref").asText()).isEqualTo("#/components/schemas/MeAccount");
        assertThat(names(document.at("/components/schemas/MeAccount/properties")))
                .containsExactlyInAnyOrder("id", "email", "name", "locale", "platformRoles", "hasPassword", "emailVerifiedAt", "onboardingPending");
        assertThat(strings(document.at("/components/schemas/MeAccount/required")))
                .containsExactlyInAnyOrder("id", "email", "name", "locale", "platformRoles", "hasPassword", "onboardingPending");
        assertThat(document.at("/components/schemas/MeAccount/properties/hasPassword/type").asText()).isEqualTo("boolean");
        assertThat(document.at("/components/schemas/MeAccount/properties/onboardingPending/type").asText()).isEqualTo("boolean");
        assertThat(document.at("/components/schemas/MeAccount/properties/emailVerifiedAt/format").asText()).isEqualTo("date-time");
        assertThat(names(document.at("/components/schemas/AccountSummary/properties")))
                .containsExactlyInAnyOrder("id", "email", "name", "locale", "platformRoles");
        assertThat(names(document.at("/components/schemas/MembershipSummary/properties")))
                .containsExactlyInAnyOrder("clubId", "roles", "activeProfile", "profiles", "memberId", "instructorId", "defaultProfile", "rememberProfile", "gender", "lastDogForClass", "lastDogForTraining");
        assertThat(strings(document.at("/components/schemas/MembershipSummary/required"))).doesNotContain("gender");
        assertThat(strings(document.at("/components/schemas/MembershipSummary/properties/gender/enum")))
                .containsExactly("MALE", "FEMALE", "OTHER");
        assertThat(strings(document.at("/components/schemas/Profile/enum"))).containsExactly("MEMBER", "INSTRUCTOR", "ADMIN");
        var requestFields = java.util.Map.ofEntries(
                java.util.Map.entry("MagicLinkRequest", List.of("email", "purpose", "client_id", "redirect_uri")),
                java.util.Map.entry("PasswordRequest", List.of("current", "new", "repeat")),
                java.util.Map.entry("ProfileRequest", List.of("activeProfile", "remember")),
                java.util.Map.entry("AccountPatchRequest", List.of("locale", "name")),
                java.util.Map.entry("RevokeRequest", List.of("token")),
                java.util.Map.entry("HandoffRequest", List.of("targetClientId")),
                java.util.Map.entry("ImpersonationRequest", List.of("reason", "bookingsOnly")),
                java.util.Map.entry("PlatformAccountRequest", List.of("email", "name", "locale", "passwordHash")),
                java.util.Map.entry("AccountPasswordRequest", List.of("passwordHash")),
                java.util.Map.entry("OnboardingRequest", List.of("consentAccepted", "consentVersion", "fields", "imageConsent")),
                java.util.Map.entry("OnboardingFields", List.of("name", "locale", "phone")));
        requestFields.forEach((schema, fields) -> assertThat(names(document.path("components").path("schemas").path(schema).path("properties")))
                .as(schema).containsExactlyInAnyOrderElementsOf(fields));
        assertThat(strings(document.at("/components/schemas/OnboardingRequest/required")))
                .containsExactlyInAnyOrder("consentAccepted", "consentVersion");
        assertThat(document.at("/components/schemas/OnboardingRequest/properties/fields/$ref").asText())
                .isEqualTo("#/components/schemas/OnboardingFields");
        assertThat(document.at("/components/schemas/OnboardingFields/required")).isEmpty();
        assertThat(names(document.at("/components/schemas/OnboardingState/properties")))
                .containsExactlyInAnyOrder("pending", "postponeRemaining", "requiredConsent", "fields", "imageConsent");
        assertThat(strings(document.at("/components/schemas/OnboardingState/required")))
                .containsExactlyInAnyOrder("pending", "postponeRemaining", "fields");
        assertThat(document.at("/components/schemas/OnboardingState/properties/pending/type").asText()).isEqualTo("boolean");
        assertThat(document.at("/components/schemas/OnboardingState/properties/postponeRemaining/type").asText()).isEqualTo("integer");
        assertThat(document.at("/components/schemas/OnboardingState/properties/fields/items/$ref").asText())
                .isEqualTo("#/components/schemas/OnboardingField");
        assertThat(document.at("/components/schemas/OnboardingState/properties/requiredConsent/$ref").asText())
                .isEqualTo("#/components/schemas/RequiredConsent");
        assertThat(document.at("/components/schemas/OnboardingState/properties/requiredConsent").has("type")).isFalse();
        assertThat(strings(document.at("/components/schemas/RequiredConsent/type"))).containsExactlyInAnyOrder("object", "null");
        assertThat(names(document.at("/components/schemas/OnboardingField/properties")))
                .containsExactlyInAnyOrder("key", "value", "required");
        assertThat(strings(document.at("/components/schemas/OnboardingField/required")))
                .containsExactlyInAnyOrder("key", "required");
        assertThat(strings(document.at("/components/schemas/OnboardingField/properties/value/type")))
                .containsExactlyInAnyOrder("string", "null");
        assertThat(names(document.at("/components/schemas/RequiredConsent/properties")))
                .containsExactlyInAnyOrder("policy", "version", "url");
        assertThat(strings(document.at("/components/schemas/RequiredConsent/required")))
                .containsExactlyInAnyOrder("policy", "version", "url");
        assertThat(strings(document.at("/components/schemas/RequiredConsent/properties/policy/enum")))
                .containsExactly("PLATFORM", "CLUB");
        assertThat(document.at("/components/schemas/RequiredConsent/properties/url/format").asText()).isEqualTo("uri");
        for (var route : java.util.Map.of("/api/v1/me/onboarding", List.of("get", "put"),
                "/api/v1/me/onboarding/postpone", List.of("post")).entrySet()) {
            for (String method : route.getValue()) {
                assertThat(document.path("paths").path(route.getKey()).path(method)
                        .at("/responses/200/content/application~1json/schema/$ref").asText())
                        .isEqualTo("#/components/schemas/OnboardingState");
            }
        }
        var onboarding = document.path("paths").path("/api/v1/me/onboarding").path("put");
        assertThat(onboarding.at("/responses/400/description").asText()).contains("VALIDATION_ERROR", "LOCALE_NOT_SUPPORTED");
        assertThat(onboarding.at("/responses/422/description").asText()).contains("CONSENT_VERSION_OUTDATED");
        assertThat(document.path("paths").path("/api/v1/me/onboarding/postpone").path("post").has("requestBody")).isFalse();
        var token = document.path("paths").path("/oauth2/token").path("post");
        assertThat(names(token.path("x-grants"))).containsExactlyInAnyOrder("password", "urn:agilityhub:grant:magic-link",
                "urn:agilityhub:grant:handoff", "authorization_code", "refresh_token");
        assertThat(strings(token.at("/x-grants/urn:agilityhub:grant:handoff/required"))).contains("client_id", "token");
        assertThat(token.at("/responses/200/headers/Set-Cookie/description").asText()).contains("HttpOnly", "SameSite=Strict", "Path=/oauth2/token");
        assertThat(strings(token.at("/x-grants/refresh_token/required"))).containsExactly("client_id");
        assertThat(strings(document.at("/components/schemas/TokenResponse/required"))).doesNotContain("refresh_token");
        assertThat(document.at("/components/schemas/RevokeRequest/required")).isEmpty();
        var platformRoles = document.path("paths").path("/api/v1/platform/accounts/{id}/platform-roles");
        for (String method : List.of("get", "put")) {
            assertThat(platformRoles.path(method).at("/responses/200/content/application~1json/schema/$ref").asText())
                    .isEqualTo("#/components/schemas/PlatformRoles");
            assertThat(platformRoles.path(method).path("description").asText()).contains("AGILITYHUB_ADMIN");
        }
        assertThat(platformRoles.path("put").at("/responses/409/description").asText()).contains("LAST_PLATFORM_ADMIN");
        assertThat(strings(document.at("/components/schemas/PlatformRoles/required"))).containsExactly("platformRoles");
        assertThat(token.at("/responses/429/headers/Retry-After")).isNotEmpty();
        assertThat(document.path("paths").path("/api/v1/auth/magic-link").at("/post/responses/202/content")).isEmpty();
        assertThat(document.path("paths").path("/api/v1/auth/magic-link").at("/post/responses/429/headers/Retry-After")).isNotEmpty();
        assertThat(document.path("paths").path("/connect/logout").at("/get/responses/302/content")).isEmpty();
        assertThat(document.path("paths").path("/api/v1/me/sessions").at("/get/responses/200/content/application~1json/schema/type").asText()).isEqualTo("array");
    }

    @Test void T_01_25_identityContractMatchesS01BodiesRolesAndResponseSchemas() throws Exception {
        var response = mvc.perform(get("/api/v1/openapi.json")).andExpect(status().isOk()).andReturn().getResponse();
        assertIdentityContract(mapper.readTree(response.getContentAsString()));
    }

    @Test void T_01_23_identityLocaleSchemasExposeAllSevenProductLanguages() throws Exception {
        var response = mvc.perform(get("/api/v1/openapi.json")).andExpect(status().isOk()).andReturn().getResponse();
        var document = mapper.readTree(response.getContentAsString());
        for (String schema : List.of("MeAccount", "AccountSummary", "AccountPatchRequest", "OnboardingFields", "PlatformAccountRequest")) {
            assertThat(strings(document.at("/components/schemas/" + schema + "/properties/locale/enum")))
                    .as(schema).containsExactly("ca", "es", "en", "fr", "de", "no", "pt");
        }
    }

    private JsonNode sorted(JsonNode node) {
        if (node.isObject()) {
            var result = mapper.createObjectNode();
            names(node).stream().sorted().forEach(name -> result.set(name, sorted(node.get(name))));
            return result;
        }
        if (node.isArray()) {
            var result = mapper.createArrayNode();
            node.forEach(value -> result.add(sorted(value)));
            return result;
        }
        return node;
    }

    private void assertReferencesResolve(JsonNode node, JsonNode document) {
        if (node.has("$ref")) {
            String ref = node.path("$ref").asText();
            assertThat(ref).startsWith("#/");
            assertThat(document.at(ref.substring(1)).isMissingNode()).as(ref).isFalse();
        }
        node.forEach(child -> assertReferencesResolve(child, document));
    }

    private List<String> names(JsonNode node) {
        var names = new ArrayList<String>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    private List<String> strings(JsonNode node) {
        return StreamSupport.stream(node.spliterator(), false).map(JsonNode::asText).toList();
    }
}
