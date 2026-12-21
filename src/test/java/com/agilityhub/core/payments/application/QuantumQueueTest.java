package com.agilityhub.core.payments.application;

import com.agilityhub.core.payments.application.QuantumQueue.*;
import com.agilityhub.core.shared.application.CurrentUser;
import com.agilityhub.core.shared.application.TenantContext;
import com.agilityhub.core.shared.domain.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import static org.assertj.core.api.Assertions.*;

class QuantumQueueTest {
    @TempDir Path root;
    QuantumQueue queue;
    Path box;
    @BeforeEach void provision() throws Exception {
        var env = new MockEnvironment().withProperty("core.storage.mode", "filesystem")
                .withProperty("core.storage.root", root.toRealPath().toString())
                .withProperty("core.hosted-demo.enabled", "true").withProperty("email.delivery-enabled", "false")
                .withProperty("core.storage.signing-key", Base64.getEncoder().encodeToString(new byte[32]));
        env.setActiveProfiles("prod");
        Files.setPosixFilePermissions(root, PosixFilePermissions.fromString("rwx------"));
        var marker = Files.writeString(root.resolve(".clubs-private-storage"), "clubs-private-storage-v1");
        Files.setPosixFilePermissions(marker, PosixFilePermissions.fromString("rw-------"));
        box = Files.createDirectories(root.resolve("quantum/alpha/staff"));
        Files.createFile(box.resolve("enabled"));
        queue = new QuantumQueue(env, Clock.systemUTC(), new ObjectMapper());
        var jwt = Jwt.withTokenValue("test").header("alg", "none").subject("staff").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void T_12_19_atomicHandoffAndScopedPolling() throws Exception {
        try (var tenant = TenantContext.open("alpha"); var actor = CurrentUser.open(new CurrentUser("staff", "Staff", null, null))) {
            assertThat(queue.status(null).enabled()).isTrue();
            assertThatThrownBy(queue::extension).isInstanceOf(ApiException.class);
            Files.writeString(box.getParent().resolve("extension.zip"), "zip");
            assertThat(queue.extension()).isEqualTo("zip".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            UUID export = UUID.randomUUID();
            var id = queue.submit(new QuantumCommand(QuantumOperation.prepare, "2027-01", export, null, null, null)).jobId();
            assertThat(Files.readString(box.resolve(id + ".job"))).contains(export.toString(), "alpha", "staff");
            assertThat(queue.status(id).state()).isEqualTo("pending");
            Files.move(box.resolve(id + ".job"), box.resolve(id + ".running"));
            assertThat(queue.status(id).state()).isEqualTo("pending");
            var answer = box.resolve(id + ".reply");
            Files.writeString(answer, "{\"stage\":\"progress\",\"done\":5}");
            assertThat(queue.status(id).result().done()).isEqualTo(5);
            Files.writeString(answer, "{\"stage\":\"preview\",\"secret\":\"ignored\"}");
            assertThat(queue.status(id).state()).isEqualTo("finished");
            assertThatThrownBy(() -> queue.status(UUID.randomUUID())).isInstanceOf(ApiException.class);
            assertThatThrownBy(() -> queue.submit(new QuantumCommand(QuantumOperation.reserve, "2027-01", null, null, null, List.of()))).isInstanceOf(ApiException.class);
            assertThatThrownBy(() -> queue.submit(new QuantumCommand(QuantumOperation.prepare, "2027-01", null, null, null, null))).isInstanceOf(ApiException.class);
            Files.delete(box.resolve("enabled"));
            assertThatThrownBy(() -> queue.status(id)).isInstanceOf(ApiException.class);
        }
    }

    @Test void T_12_19_noGrantInheritanceAcrossTenantsOrSupport() {
        try (var tenant = TenantContext.open("beta"); var actor = CurrentUser.open(new CurrentUser("staff", "Staff", null, null))) {
            assertThat(queue.status(null).enabled()).isFalse();
            assertThatThrownBy(() -> queue.submit(new QuantumCommand(QuantumOperation.resume, "2027-01", null, null, null, null))).isInstanceOf(ApiException.class);
        }
        try (var tenant = TenantContext.open("alpha"); var actor = CurrentUser.open(new CurrentUser("staff", "Staff", null, null,
                new CurrentUser.Support("grant", "staff", "Staff", null)))) {
            assertThatThrownBy(() -> queue.status(null)).isInstanceOf(ApiException.class);
        }
    }
}
