package com.agilityhub.core.clubs.bookings.api;

import com.agilityhub.core.platform.application.Module;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.query.Update;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;
import static org.springframework.http.HttpMethod.*;

class InstructorSupportIT extends BookingFixtures {
    private static final String DAY = "/instructor-support/day?date=2026-10-07";
    private static final String SHEET = "/instructor-support/classes/s08-wed/attendance";
    private static final String TASKS = "/instructor-support/classes/s08-wed/students/s08-d-duna/tasks";
    @BeforeEach void assignSupport() {
        modules(Module.TASKS, Module.WAITLIST);
        mongo.save(new Document("_id", "s08-support").append("clubId", CLUB).append("memberId", "s08-m-pere")
                .append("shortName", "Pere").append("active", true).append("schedulingOnly", true).append("version", 0), "instructors");
        mongo.updateFirst(query(where("_id").is("s08-wed")), new Update().addToSet("instructorIds", "s08-support"), "class_sessions");
    }

    @Test void supportSeesAssignedClassesAndSavesAttendanceInsideTheInstructorWindow() throws Exception {
        var booking = book(as("laura"), "wed", "s08-d-duna").path("id").asText();
        assertThat(call(GET,"/me",null,as("pere"),200).path("instructorSupport").asBoolean()).isTrue();
        assertThat(call(GET,"/me",null,as("joan"),200).has("instructorSupport")).isFalse();
        var day = call(GET,DAY,null,as("pere"),200);
        assertThat(day.path("classes").findValuesAsText("id")).contains("s08-wed");
        assertThat(day.path("instructors").size()).isEqualTo(1);
        assertThat(day.path("ringBlocks").size()).isZero();
        call(GET,DAY,null,as("joan"),403);
        call(GET,"/instructor/day",null,as("pere"),403);
        call(GET,SHEET.replace("s08-wed","s08-thu"),null,as("pere"),404);
        call(GET,SHEET,null,as("joan"),403);
        var sheet = call(GET,SHEET,null,as("pere"),200);
        assertThat(sheet.path("rows").findValuesAsText("dogId")).contains("s08-d-duna");
        clock.setInstant(local("2026-10-07T18:55"));
        var body = Map.of("version",sheet.at("/sheet/version").asLong(),"items",List.of(Map.of("bookingId",booking,"state","PRESENT")));
        String key = UUID.randomUUID().toString();
        call(PUT,SHEET,body,as("pere"),200,key);
        revoke();
        call(PUT,SHEET,body,as("pere"),403,key);
        call(GET,SHEET,null,as("pere"),403);
    }

    @Test void supportManagesTasksOfTheAssignedStudentAndLosesAccessAfterRevocation() throws Exception {
        book(as("laura"),"wed","s08-d-duna");
        var body = Map.of("text", "Practicar el gir");
        String key = UUID.randomUUID().toString();
        var task = call(POST,TASKS,body,as("pere"),201,key);
        assertThat(call(POST,TASKS,body,as("pere"),201,key)).isEqualTo(task);
        assertThat(call(GET,TASKS,null,as("pere"),200).size()).isEqualTo(1);
        call(GET,TASKS.replace("s08-d-duna","s08-d-rock"),null,as("pere"),404);
        call(GET,TASKS,null,as("joan"),403);
        call(POST,"/tasks",Map.of("dogId","s08-d-duna","text","global"),as("pere"),403,UUID.randomUUID().toString());
        String item = TASKS + "/" + task.path("id").asText();
        long version = task.path("version").asLong();
        for (String action : List.of("EDIT","COMPLETE","REOPEN","DELETE")) {
            call(PATCH,item,Map.of("action",action,"text","Nou text","version",version++),as("pere"),204);
        }
        assertThat(call(GET,TASKS,null,as("pere"),200).size()).isZero();
        revoke();
        call(GET,TASKS,null,as("pere"),403);
        call(POST,TASKS,body,as("pere"),403,key);
    }

    private void revoke() {
        mongo.updateFirst(query(where("_id").is("s08-support")),new Update().set("active",false),"instructors");
    }
}
