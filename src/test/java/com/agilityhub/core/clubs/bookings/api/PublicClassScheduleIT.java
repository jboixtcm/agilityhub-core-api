package com.agilityhub.core.clubs.bookings.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PublicClassScheduleIT extends BookingFixtures {
    private static final String PATH = "/api/v1/public/class-schedule";
    private static final String WEBSITE = "https://school.example.test";

    private JsonNode rows() throws Exception {
        var result = mvc.perform(get(PATH).header("Host", HOST).header("Accept-Language", "es").header("Origin", WEBSITE))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", WEBSITE))
                .andExpect(header().string("Content-Language", "es")).andReturn();
        return mapper.readTree(result.getResponse().getContentAsByteArray()).path("classes");
    }

    @Test void T_08_04_publicationIsOffByDefaultAndLimitedToOneClubAndOneRoute() throws Exception {
        mvc.perform(get(PATH).header("Host", HOST)).andExpect(status().isNotFound());
        parameter("bookings.publicScheduleOrigin", WEBSITE);
        mvc.perform(get(PATH).header("Host", OTHER_HOST)).andExpect(status().isNotFound());
        mvc.perform(get(PATH).header("Host", HOST).header("Origin", WEBSITE + ".invalid")).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/branding").header("Host", HOST).header("Origin", WEBSITE)).andExpect(status().isForbidden());
        parameter("signup.publicPhone", "+12025550130");
        parameter("signup.imageConsentReminder", true);
        mvc.perform(get("/api/v1/branding").header("Host", HOST)).andExpect(status().isOk())
                .andExpect(jsonPath("$.signup.publicPhone").value("+12025550130"))
                .andExpect(jsonPath("$.signup.imageConsentReminder").value(true));
        mvc.perform(get("/api/v1/branding").header("Host", OTHER_HOST)).andExpect(status().isOk())
                .andExpect(jsonPath("$.signup.publicPhone").doesNotExist())
                .andExpect(jsonPath("$.signup.imageConsentReminder").doesNotExist());
    }

    @Test void T_08_04_publicRowsOnlyShowFutureActiveClassesInTheBookingWindow() throws Exception {
        parameter("bookings.publicScheduleOrigin", WEBSITE);
        session("past", "2026-10-06T09:00", 3, List.of());
        session("outside", "2026-10-27T12:00", 3, List.of());
        session("private", "2026-10-08T12:00", 3, List.of());
        mongo.updateFirst(Query.query(Criteria.where("_id").is("s08-private")), new Update().set("state", "DRAFT"), "class_sessions");
        var rows = rows();
        assertThat(rows).hasSize(9);
        assertThat(rows.get(0).toString()).contains("Classe wed", "2026-10-07", "18:50", "19:50", "BOOKABLE");
        assertThat(rows.get(0).size()).isEqualTo(7);
        assertThat(rows.toString()).doesNotContain("s08-", "Estela", "private", "past", "outside");
        assertThat(rows.get(8).path("state").asText()).isEqualTo("NOT_YET_OPEN");
        assertThat(rows.get(8).path("opensAtLocal").asText()).startsWith("2026-10-11T20:00");
        clock.setInstant(local("2026-10-11T20:00"));
        assertThat(rows().get(2).path("state").asText()).isEqualTo("BOOKABLE");
    }

    @Test void T_08_21_fifoSeatIsNotPublicUntilTheOfferExpires() throws Exception {
        parameter("bookings.publicScheduleOrigin", WEBSITE);
        parameter("waitlist.mode", "FIFO");
        var booking = book(as("pere"), "last", "s08-d-nit");
        join(as("laura"), "last", "s08-d-duna", 201);
        cancel(as("pere"), booking.path("id").asText(), 200);
        dispatch();
        var last = rows().get(3);
        assertThat(last.path("description").asText()).isEqualTo("Classe last");
        assertThat(last.path("freeSeats").asInt()).isZero();
        assertThat(last.path("state").asText()).isEqualTo("WAITLIST_OPEN");
        clock.setInstant(NOW.plusSeconds(1800));
        assertThat(rows().get(3).path("freeSeats").asInt()).isOne();
    }
}
