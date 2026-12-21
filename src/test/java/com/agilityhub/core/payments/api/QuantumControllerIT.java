package com.agilityhub.core.payments.api;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class QuantumControllerIT extends BillingItSupport {
    private static final String ROUTE = "/api/v1/billing/quantum";

    @Test void T_12_19_noTenantOptInDoesNotExposeAccountingOrCreateJobs() throws Exception {
        for (String tenant : List.of(CLUB, OTHER)) {
            error(as(get(ROUTE + "/extension"), tenant, "ADMIN", null), 404, "NOT_FOUND");
            assertThat(ok(as(get(ROUTE), tenant, "ADMIN", null), 200).path("enabled").asBoolean()).isFalse();
            error(as(keyed(post(ROUTE), Map.of("cmd", "resume", "month", "2027-01")), tenant, "ADMIN", null), 404, "NOT_FOUND");
        }
        for (String role : List.of("MEMBER", "INSTRUCTOR")) {
            error(as(get(ROUTE + "/extension"), CLUB, role, "puig"), 403, "FORBIDDEN");
            error(as(get(ROUTE), CLUB, role, "puig"), 403, "FORBIDDEN");
            error(as(keyed(post(ROUTE), Map.of("cmd", "resume", "month", "2027-01")), CLUB, role, "puig"), 403, "FORBIDDEN");
        }
        error(admin(keyed(post(ROUTE), Map.of("cmd", "resume", "month", "invalid"))), 400, "VALIDATION_ERROR");
        modules(CLUB, List.of());
        error(admin(get(ROUTE)), 404, "MODULE_DISABLED");
        error(admin(keyed(post(ROUTE), Map.of("cmd", "resume", "month", "2027-01"))), 404, "MODULE_DISABLED");
    }
}
