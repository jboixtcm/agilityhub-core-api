package com.agilityhub.core.payments.api;

import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class ManualPaymentChangesIT extends BillingItSupport {
    static Map<String,Object> euros(int minor) { return Map.of("amountMinor",minor,"currency","EUR"); }

    @Test void aPaymentSettlesAnExistingEntryAndAStaleSecondCollectionCannotOverwriteIt() throws Exception {
        var entry = ok(admin(keyed(post("/api/v1/upfront-payments"), Map.of("memberId","puig","concept","ENTRY_FEE","amountDue",euros(6000),
                "amountPaid",euros(0),"paidAt","2026-08-25","channel","CASH"))),201);
        var path = "/api/v1/upfront-payments/" + entry.get("id").asText() + "/adjustments";
        var settle = Map.of("action","SETTLE","expectedPaid",euros(0),"expectedDue",euros(6000),"expectedStatus","DUE",
                "amount",euros(2000),"channel","CASH","paidOn","2026-08-25","reason","Cash received");
        var partial = ok(admin(keyed(post(path),settle)),200);
        assertThat(partial.get("id")).isEqualTo(entry.get("id"));
        assertThat(partial.get("status").asText()).isEqualTo("PARTIAL");
        error(admin(keyed(post(path),settle)),409,"STALE_VERSION");
        var waived = ok(admin(keyed(post(path),Map.of("action","CANCEL","expectedPaid",euros(2000),"expectedDue",euros(6000),
                "expectedStatus","PARTIAL","reason","Balance waived"))),200);
        assertThat(waived.get("status").asText()).isEqualTo("PAID");
        assertThat(waived.at("/amountDue/amountMinor").asInt()).isEqualTo(2000);
        var reverse = ok(admin(keyed(post(path),Map.of("action","REVERSE","expectedPaid",euros(2000),"expectedDue",euros(2000),
                "expectedStatus","PAID","reason","Duplicate record"))),200);
        assertThat(reverse.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(reverse.at("/amountPaid/amountMinor").asInt()).isZero();
    }
}
