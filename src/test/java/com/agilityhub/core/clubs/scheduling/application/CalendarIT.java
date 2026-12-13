package com.agilityhub.core.clubs.scheduling.application;

import com.agilityhub.core.clubs.scheduling.domain.*;
import com.agilityhub.core.clubs.scheduling.persistence.*;
import com.agilityhub.core.clubs.catalogs.persistence.*;
import com.agilityhub.core.clubs.catalogs.application.*;
import com.agilityhub.core.platform.application.*;
import com.agilityhub.core.platform.application.audit.AuditAction;
import com.agilityhub.core.platform.persistence.*;
import com.agilityhub.core.platform.support.PlatformFixtures;
import com.agilityhub.core.shared.application.*;
import com.agilityhub.core.shared.domain.*;
import com.agilityhub.core.support.*;
import com.fasterxml.jackson.databind.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.bson.Document;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agilityhub.core.clubs.scheduling.application.ports.*;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.identity.persistence.*;
import com.agilityhub.core.identity.domain.Role;
import com.agilityhub.core.clubs.messaging.application.*;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.transaction.support.*;

@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Import(CalendarIT.Ports.class)
class CalendarIT extends AbstractIntegrationTest {
    static final String CLUB="planning-a",OTHER="planning-b",HOST="planning.example.test";
    @Autowired MockMvc mvc; @Autowired ObjectMapper mapper; @Autowired MongoTemplate mongo;
    @Autowired ClubRepository clubs; @Autowired ClubConfigService configs; @Autowired HostTenantResolver hosts;
    @Autowired TemplateQuery templateQuery; @Autowired CatalogRepository<Level> levels; @Autowired ClassSessionRepository sessions;
    @Autowired ClassSessionService service; @Autowired RingBlockService blocks; @Autowired ClassCancellationUseCase cancellations;
    @Autowired SchedulingTransactions transactions; @Autowired Doubles doubles; @Autowired OutboxDispatcher dispatcher;
    @Autowired EmailSender sender; @Autowired TransactionTemplate tx;
    @Autowired com.agilityhub.core.clubs.messaging.application.engine.NotificationDispatcher notificationDispatcher;
    @BeforeEach void prepare() {
        doubles=org.springframework.test.util.AopTestUtils.getTargetObject(doubles); doubles.clear();
        clock.setInstant(Instant.parse("2026-08-24T04:00:00Z"));
        for (String collection : List.of("parameters", "levels", "rings", "instructors", "week_templates", "weeks", "class_sessions", "members", "dogs", "idempotency_records", "audit_entries", "domain_events", "ring_blocks", "notifications", "memberships")) {
            mongo.remove(Query.query(Criteria.where("clubId").in(CLUB, OTHER)), collection);
        }
        mongo.remove(Query.query(Criteria.where("_id").in(CLUB, OTHER)), Club.class);
        for (String id : List.of(CLUB, OTHER)) {
            var club = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.valueToTree(PlatformFixtures.club(id, id.equals(CLUB) ? HOST : "other.planning.example.test"));
            club.set("locales", mapper.valueToTree(List.of("ca", "es", "en"))); clubs.save(mapper.convertValue(club, Club.class));
            configs.invalidate(id); templateQuery.invalidate(id);
        }
        hosts.invalidate(); int order = 0;
        for (String name : List.of("Cadells", "A", "B", "C", "D", "E", "F", "G")) {
            try (var tenant = TenantContext.open(CLUB)) { levels.insert(new Level("plan-level-" + name, CLUB, name.toUpperCase(), new LocalizedText(Map.of("ca", name, "es", name, "en", name), "ca"),
                    order++, "#112233", name.equals("C") ? 4 : 5, false, true, true, 0, clock.instant(), clock.instant(), "admin", "admin")); }
        }
        mongo.insert(new Ring("plan-ring", CLUB, "Example", "EX", "#112233", false, null, 0, true, 0, clock.instant(), clock.instant(), "admin", "admin"));
        for (String id : List.of("plan-instructor", "plan-instructor-2")) {
            mongo.insert(new Instructor(id, CLUB, id + "-member", id, "#112233", true, 0, clock.instant(), clock.instant(), "admin", "admin"));
        }
    }
    MockHttpServletRequestBuilder call(String method, String path, Object body) throws Exception {
        var request = request(HttpMethod.valueOf(method), "/api/v1" + path).header("Host", HOST)
                .with(jwt().jwt(j -> j.subject("planning-admin").claim("clubId", CLUB)).authorities(() -> "ROLE_ADMIN"));
        if(method.equals("POST") && (path.equals("/ring-blocks") || path.startsWith("/class-sessions/") && path.endsWith("/cancellation"))) request.header("Idempotency-Key",UUID.randomUUID().toString());
        if (body != null) { request.contentType("application/json").content(mapper.writeValueAsString(body)); }
        return request;
    }
    JsonNode ok(String method, String path, Object body) throws Exception {
        var response = mvc.perform(call(method, path, body)).andExpect(status().is2xxSuccessful()).andReturn().getResponse();
        return response.getContentAsByteArray().length == 0 ? mapper.nullNode() : mapper.readTree(response.getContentAsByteArray());
    }
    void error(String method, String path, Object body, ErrorCode code) throws Exception {
        var response = mvc.perform(call(method, path, body)).andExpect(status().is(code.httpStatus())).andExpect(jsonPath("$.code").value(code.name())).andExpect(jsonPath("$.traceId").isNotEmpty())
                .andReturn().getResponse();
        // INC-09: one published shape for RING_HAS_BOOKINGS's details, whichever route answers it.
        if (code == ErrorCode.RING_HAS_BOOKINGS) {
            var details = mapper.readTree(response.getContentAsString()).path("details");
            assertThat(com.agilityhub.core.support.SnapshotSchemas.violations(details, "RingHasBookingsDetails")).as(path).isEmpty();
            assertThat(details.at("/bookings/0/bookingId").asText()).as(path).isNotBlank();
        }
    }
    String template(String name, String kind) throws Exception { return ok("POST", "/week-templates", Map.of("name", name, "kind", kind)).path("id").asText(); }
    JsonNode band(String id) throws Exception { return ok("POST", "/week-templates/" + id + "/bands", Map.of("startTime", "18:00", "endTime", "19:00")); }
    Map<String, Object> classBody(String band) { return new LinkedHashMap<>(Map.of("bandId", band, "dayOfWeek", "MONDAY", "ringId", "plan-ring", "instructorIds", List.of("plan-instructor"), "levelIds", List.of("plan-level-B", "plan-level-C"))); }
    JsonNode patchClass(String template, String classId, long version, String key, Object value) throws Exception {
        var patch = new LinkedHashMap<String, Object>(); patch.put("version", version); patch.put(key, value);
        return ok("PATCH", "/week-templates/" + template + "/classes/" + classId, patch);
    }
    void parameter(String key, Object value, String type) {
        mongo.remove(Query.query(Criteria.where("_id").is(CLUB + ":" + key)), Parameter.class);
        mongo.insert(new Parameter(CLUB + ":" + key, CLUB, key, value, type, "club", null, List.of(), 0L, clock.instant())); configs.invalidate(CLUB);
    }
    String session(String date,String start,String ring) throws Exception {
        var body=new LinkedHashMap<String,Object>(); body.put("date",date); body.put("startTime",start); body.put("endTime",LocalTime.parse(start).plusHours(1).toString());
        body.put("ringId",ring); body.put("instructorIds",List.of("plan-instructor")); body.put("levelIds",List.of("plan-level-D","plan-level-E","plan-level-F","plan-level-G"));
        return ok("POST","/class-sessions",body).path("id").asText();
    }
    JsonNode session(String id) throws Exception { return ok("GET","/class-sessions/"+id,null); }
    void validate(String id) throws Exception { ok("POST","/weeks/"+session(id).path("weekId").asText()+"/validation",Map.of()); }
    JsonNode memberGrid(String date,boolean staff) throws Exception {
        return mapper.readTree(mvc.perform(call("GET","/day-grid?date="+date+"&view="+(staff?"instructor":"member"),null)
                .with(jwt().jwt(j -> j.subject("planning-member").claim("clubId",CLUB)).authorities(() -> staff?"ROLE_INSTRUCTOR":"ROLE_MEMBER")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
    }
    JsonNode patch(String id,Map<String,Object> changes) throws Exception {
        var body=new LinkedHashMap<>(changes); body.put("version",session(id).path("version").asLong());return ok("PATCH","/class-sessions/"+id,body);
    }
    void modules(Module... modules) {
        var tree=(com.fasterxml.jackson.databind.node.ObjectNode)mapper.valueToTree(clubs.findById(CLUB).orElseThrow()); tree.set("modules",mapper.valueToTree(modules));
        clubs.save(mapper.convertValue(tree,Club.class));configs.invalidate(CLUB);
    }
    void counts(String id,int booked,int waiting) { mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().set("counters",Map.of("booked",booked,"waiting",waiting)),"class_sessions"); }
    /** E7-T02: one row per delivery of the S11 notifications (the E1–E6 row view). */
    List<Document> notifications(String code) { return com.agilityhub.core.support.NotificationRows.rows(mongo,CLUB,code); }
    long events(String type) { return mongo.count(Query.query(Criteria.where("clubId").is(CLUB).and("type").is(type)),"domain_events"); }
    void audit(AuditAction action) { assertThat(mongo.count(Query.query(Criteria.where("clubId").is(CLUB).and("action").is(action.name())),"audit_entries")).isPositive(); }
    @Test void T_06_09_manualTimesAcceptQuarterHoursAndIndependentMinuteBounds() throws Exception {
        parameter("classes.slotMinutes", 10, "int");
        String id=session("2026-08-29", "10:15", "plan-ring");
        assertThat(session(id).path("endTime").asText()).isEqualTo("11:15");
        var changed=patch(id,Map.of("startTime","10:17","endTime","11:23"));
        assertThat(changed.path("startTime").asText()).isEqualTo("10:17");
        assertThat(changed.path("endTime").asText()).isEqualTo("11:23");
        assertThat(changed.path("startsAt").asText()).isEqualTo("2026-08-29T08:17:00Z");
        error("PATCH","/class-sessions/"+id,Map.of("version",changed.path("version").asLong(),"endTime","10:16"),ErrorCode.INVALID_TIME_RANGE);
        error("PATCH","/class-sessions/"+id,Map.of("version",changed.path("version").asLong(),"startTime","00:01"),ErrorCode.OUTSIDE_OPENING_HOURS);
        assertThat(session(id).path("endTime").asText()).isEqualTo("11:23");
    }

    @Test @AuditCovers(AuditAction.WEEK_VALIDATED)
    void T_06_12_validateAtomicallyAndExposeDraftsOnlyAfterValidation() throws Exception {
        String id=session("2026-08-25","18:00","plan-ring"), week=session(id).path("weekId").asText();
        assertThat(memberGrid("2026-08-25",false).path("rows")).isEmpty();
        var calendar=ok("GET","/weeks/"+week+"/calendar?filter=DRAFT",null); assertThat(calendar.path("draftCount").asInt()).isEqualTo(1); assertThat(calendar.path("canValidate").asBoolean()).isTrue();
        String overlap=session("2026-08-25","18:00","plan-ring");
        error("POST","/weeks/"+week+"/validation",Map.of(),ErrorCode.WEEK_INCONSISTENT); assertThat(session(id).path("state").asText()).isEqualTo("DRAFT");
        ok("POST","/class-sessions/"+overlap+"/cancellation",Map.of("reason","DELETED"));
        var result=ok("POST","/weeks/"+week+"/validation",Map.of()); assertThat(result.path("validatedClassIds")).hasSize(1); assertThat(result.at("/validatedClassIds/0").asText()).isEqualTo(id);
        assertThat(session(id).path("state").asText()).isEqualTo("ACTIVE"); assertThat(ok("GET","/weeks/"+week,null).path("validatedAt").isMissingNode()).isFalse();
        var grid=memberGrid("2026-08-25",false); assertThat(grid.path("rows")).hasSize(1); assertThat(grid.toString()).doesNotContain("occupancy","counters","notes");
        error("POST","/weeks/"+week+"/validation",Map.of(),ErrorCode.NOTHING_TO_VALIDATE); assertThat(events("WeekValidated")).isEqualTo(1);audit(AuditAction.WEEK_VALIDATED);
        String active=session("2026-08-26","19:00",null); assertThat(session(active).path("state").asText()).isEqualTo("ACTIVE");
        var list=ok("GET","/class-sessions?filter=weekId:eq:"+week+"&filter=state:eq:ACTIVE&sort=date,asc&fields=id,state",null);assertThat(list.path("items")).hasSize(2);assertThat(list.at("/items/0").fieldNames()).toIterable().containsExactlyInAnyOrder("id","state");
        error("GET","/class-sessions?filter=bad:eq:value",null,ErrorCode.INVALID_FILTER);
        assertThat(ok("GET","/weeks/"+week+"/calendar?filter=ACTIVE",null).path("classes")).hasSize(2);
        assertThat(ok("GET","/weeks/"+week+"/calendar?filter=CANCELLED",null).path("classes")).hasSize(1);
    }
    @Test void hiddenInstructorChangesReachStaffAndMixedChangesShowOnlyTheTimeToMembers() throws Exception {
        parameter("bookings.showInstructorHoursBefore", 24, "integer");
        String id = session("2026-08-25","18:00","plan-ring");
        validate(id);
        audience(id,1,0);
        clock.setInstant(java.time.Instant.parse("2026-08-22T10:00:00Z"));
        patch(id, Map.of("instructorIds",List.of("plan-instructor-2")));
        dispatcher.dispatch();
        assertThat(notifications("N-08b")).isNotEmpty().noneMatch(n -> "student-0".equals(n.getString("accountId")));
        patch(id, Map.of("startTime","18:10","endTime","19:10","instructorIds",List.of("plan-instructor")));
        dispatcher.dispatch();
        var students = notifications("N-08b").stream().filter(n -> "student-0".equals(n.getString("accountId"))).toList();
        assertThat(students).isNotEmpty();
        assertThat(students.toString()).contains("18:10").doesNotContain("plan-instructor","Teacher");
        assertThat(SessionProjection.instructorVisible(java.time.Instant.EPOCH,java.time.Instant.EPOCH.plusSeconds(86400),24)).isTrue();
    }
    @Test @AuditCovers({AuditAction.CLASS_UPDATED_WITH_BOOKINGS,AuditAction.CLASS_RISK_EXEMPTION_CHANGED})
    void T_06_13_editPresenceCapacityVersionExemptionAndLocalizedChangeNotifications() throws Exception {
        modules(Module.SMS,Module.WAITLIST,Module.PACKS);String id=session("2026-08-25","18:00","plan-ring");validate(id);audience(id,3,0);
        var current=session(id);long version=current.path("version").asLong();
        error("PATCH","/class-sessions/"+id,Map.of("version",version,"capacity",2),ErrorCode.CAPACITY_BELOW_BOOKINGS);
        error("PATCH","/class-sessions/"+id,Map.of("version",version,"date","2026-08-26"),ErrorCode.VALIDATION_ERROR);
        patch(id,Map.of("startTime","18:10","endTime","19:10","description","Manual","capacity",4));
        error("PATCH","/class-sessions/"+id,Map.of("version",version,"notes","stale"),ErrorCode.STALE_VERSION);
        // 3 bookings × (APP + EMAIL + SMS to each of 2 phones) + the instructor's APP (R-11-03: one SMS delivery per phone).
        dispatcher.dispatch();assertThat(notifications("N-08b")).hasSize(13);assertThat(notifications("N-08a")).isEmpty();
        assertThat(notifications("N-08b").stream().filter(n -> n.getString("channel").equals("APP")).toList().toString()).contains("18:00","18:10","Time");
        var reset=new LinkedHashMap<String,Object>();reset.put("capacity",null);reset.put("description",null);reset.put("ringId",null);reset.put("notes",null);
        var changed=patch(id,reset);assertThat(changed.path("capacityMode").asText()).isEqualTo("AUTO");assertThat(changed.path("displayDescription").asText()).isEqualTo("D i sup.");
        dispatcher.dispatch();long notices=notifications("N-08b").size();
        patch(id,Map.of("levelIds",List.of("plan-level-B")));dispatcher.dispatch();assertThat(notifications("N-08b")).hasSize((int)notices);
        ok("POST","/class-sessions/"+id+"/risk-exemption",Map.of("exempt",true));ok("POST","/class-sessions/"+id+"/risk-exemption",Map.of("exempt",true));
        patch(id,Map.of("riskExempt",false));assertThat(events("ClassRiskExemptionChanged")).isEqualTo(2);audit(AuditAction.CLASS_UPDATED_WITH_BOOKINGS);audit(AuditAction.CLASS_RISK_EXEMPTION_CHANGED);
        String draft=session("2026-09-01","18:00",null);error("POST","/class-sessions/"+draft+"/risk-exemption",Map.of("exempt",true),ErrorCode.INVALID_STATE);
        // S10 §7 (E6-T01): attendanceSummary belongs to S10; a planning PATCH copies it untouched and cannot clear it, not even by sending it.
        var summary=new ClassSession.AttendanceSummary(3,2,1,0,1,Instant.parse("2026-08-24T03:00:00Z"),"Estel");
        mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().set("attendanceSummary",new Document("version",3).append("marked",2).append("present",1)
                .append("notified",0).append("noShow",1).append("savedAt",Date.from(summary.savedAt())).append("savedByName","Estel")),"class_sessions");
        patch(id,Map.of("notes","after the attendance"));
        assertThat(mongo.findById(id,ClassSession.class).attendanceSummary()).isEqualTo(summary);
        var clearing=new LinkedHashMap<String,Object>();clearing.put("notes","again");clearing.put("attendanceSummary",null);clearing.put("version",session(id).path("version").asLong());
        mvc.perform(call("PATCH","/class-sessions/"+id,clearing)).andReturn();
        assertThat(mongo.findById(id,ClassSession.class).attendanceSummary()).isEqualTo(summary);
        assertThat(session(id).has("attendanceSummary")).isFalse();
    }
    @Test void T_10_09_calendarAndInstructorGridExposeTheS10AttendanceStatus() throws Exception {
        String id=session("2026-08-25","18:00","plan-ring");validate(id);String week=session(id).path("weekId").asText();counts(id,2,0);
        assertThat(calendarClass(week,id).path("attendanceStatus").asText()).isEqualTo("NONE");
        clock.setInstant(Instant.parse("2026-08-25T10:00:00Z"));
        assertThat(calendarClass(week,id).path("attendanceStatus").asText()).isEqualTo("PENDING");
        mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().set("attendanceSummary",new Document("version",1).append("marked",2).append("present",2)
                .append("notified",0).append("noShow",0)),"class_sessions");
        assertThat(calendarClass(week,id).path("attendanceStatus").asText()).isEqualTo("DONE");
        var cell=memberGrid("2026-08-25",true).at("/rows/0/cells/0");
        assertThat(cell.path("classId").asText()).isEqualTo(id);assertThat(cell.path("attendanceStatus").asText()).isEqualTo("DONE");
        assertThat(memberGrid("2026-08-25",false).toString()).doesNotContain("attendanceStatus");
        clock.setInstant(Instant.parse("2026-08-26T21:59:59Z"));
        assertThat(calendarClass(week,id).path("attendanceStatus").asText()).isEqualTo("DONE");
        clock.setInstant(Instant.parse("2026-08-26T22:00:00Z"));
        assertThat(calendarClass(week,id).path("attendanceStatus").asText()).isEqualTo("CLOSED");
    }
    /** E6-T01 round 2: a NOTIFIED row after the class end keeps its booking ACTIVE (R-10-05) and is counted once (R-10-02). */
    @Test void T_10_09_notifiedAfterTheClassEndIsCountedOnceInCalendarAndDayGrid() throws Exception {
        String id=session("2026-08-25","18:00","plan-ring");validate(id);String week=session(id).path("weekId").asText();
        clock.setInstant(Instant.parse("2026-08-25T19:00:00Z"));
        // 2 live bookings: one PRESENT, one NOTIFIED after the end (still ACTIVE); every row of the sheet is marked.
        counts(id,2,0);
        mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().set("attendanceSummary",new Document("version",1).append("marked",2).append("present",1)
                .append("notified",1).append("noShow",0).append("notifiedAfterEnd",1)),"class_sessions");
        assertThat(mongo.findById(id,ClassSession.class).attendanceSummary().notifiedAfterEnd()).isEqualTo(1);
        assertThat(calendarClass(week,id).path("attendanceStatus").asText()).isEqualTo("DONE");
        assertThat(memberGrid("2026-08-25",true).at("/rows/0/cells/0/attendanceStatus").asText()).isEqualTo("DONE");
        // Plus one NOTIFIED in time: its seat was released, so it is a third row outside `booked`, still unmarked.
        mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().set("attendanceSummary.notified",2),"class_sessions");
        assertThat(calendarClass(week,id).path("attendanceStatus").asText()).isEqualTo("PENDING");
        assertThat(memberGrid("2026-08-25",true).at("/rows/0/cells/0/attendanceStatus").asText()).isEqualTo("PENDING");
        mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().set("attendanceSummary.marked",3),"class_sessions");
        assertThat(calendarClass(week,id).path("attendanceStatus").asText()).isEqualTo("DONE");
        assertThat(memberGrid("2026-08-25",true).at("/rows/0/cells/0/attendanceStatus").asText()).isEqualTo("DONE");
        // A summary written before the counter existed reads notifiedAfterEnd = 0.
        mongo.updateFirst(Query.query(Criteria.where("_id").is(id)),new Update().unset("attendanceSummary.notifiedAfterEnd"),"class_sessions");
        assertThat(mongo.findById(id,ClassSession.class).attendanceSummary().notifiedAfterEnd()).isZero();
    }
    JsonNode calendarClass(String week,String id) throws Exception {
        for(var item:ok("GET","/weeks/"+week+"/calendar?filter=ACTIVE",null).path("classes")) if(item.path("id").asText().equals(id)) return item;
        throw new AssertionError("class "+id+" not in the calendar");
    }
    void person(String member,String account,String name,Role role,String locale) {
        if(account!=null) {
            mongo.save(new Account(account,account+"@example.test",name,locale,null,Set.of(),Account.Status.ACTIVE,null,Map.of(),false,clock.instant()));
            mongo.save(new Membership(account,account,CLUB,member,Set.of(role),Membership.Status.ACTIVE,role));
        }
        mongo.save(new Document("_id",member).append("clubId",CLUB).append("accountId",account).append("firstName",name).append("lastName1","Example").append("status","ACTIVE")
                .append("contactEmails",List.of(Map.of("email",member+"@example.test"))).append("phones",List.of(Map.of("prefix","+34","number","600000001"),Map.of("prefix","+34","number","600000002"))).append("signup",Map.of("locale",locale)),"members");
    }
    void audience(String id,int booked,int waiting) {
        person("plan-instructor-member","teacher-account","Teacher",Role.INSTRUCTOR,"ca");person("admin-member","admin-account","Admin",Role.ADMIN,"ca");
        for(int i=0;i<booked+waiting;i++) {
            String member="student-"+i,dog="dog-"+i;person(member,member,"Student"+i,Role.MEMBER,i==0?"en":"ca");
            mongo.save(new Document("_id",dog).append("clubId",CLUB).append("memberId",member).append("name","Dog"+i).append("levelId","plan-level-D"),"dogs");
            if(i<booked) doubles.bookings.computeIfAbsent(id,k -> new ArrayList<>()).add(new ClassBookingsPort.BookingRef("booking-"+i,member,dog,i<2));
            else doubles.waiting.computeIfAbsent(id,k -> new ArrayList<>()).add(new ClassBookingsPort.WaitlistRef("wait-"+i,member,dog));
        }
        doubles.holds.put(id,new HashSet<>(List.of("hold-1","hold-2")));
        counts(id,booked,waiting);((FakeEmailSender)sender).clear();
    }
    @Test @AuditCovers(AuditAction.CLASS_CANCELLED)
    void T_06_14_T_06_15_T_06_34_cancellationRollsBackAndDeliversEveryDogInRecipientLocaleOnce() throws Exception {
        modules(Module.SMS,Module.WAITLIST,Module.PACKS);String id=session("2026-08-25","18:00","plan-ring");validate(id);audience(id,4,2);
        var preview=ok("GET","/class-sessions/"+id+"/cancellation-preview",null);assertThat(preview.path("bookings")).hasSize(4);assertThat(preview.path("waitlistCount").asInt()).isEqualTo(2);
        assertThat(preview.at("/bookings/0/channels").toString()).isEqualTo("[\"APP\",\"EMAIL\",\"SMS\"]");assertThat(preview.at("/bookings/0/phoneCount").asInt()).isEqualTo(2);
        error("POST","/class-sessions/"+id+"/cancellation",Map.of("reason","CLUB_MANUAL"),ErrorCode.ADMIN_TEXT_REQUIRED);
        doubles.fail=true;mvc.perform(call("POST","/class-sessions/"+id+"/cancellation",Map.of("reason","CLUB_MANUAL","adminText","Rain"))).andExpect(status().isInternalServerError());doubles.fail=false;
        assertThat(session(id).path("state").asText()).isEqualTo("ACTIVE");assertThat(doubles.activeBookings(id)).hasSize(4);assertThat(doubles.liveWaitlist(id)).hasSize(2);assertThat(events("PackRefunded")).isZero();assertThat(doubles.holds.get(id)).hasSize(2);
        String key=UUID.randomUUID().toString();var body=Map.of("reason","CLUB_MANUAL","adminText","Rain: please choose another class.");
        var first=mvc.perform(call("POST","/class-sessions/"+id+"/cancellation",body).with(r -> {r.removeHeader("Idempotency-Key");r.addHeader("Idempotency-Key",key);return r;})).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var repeat=mvc.perform(call("POST","/class-sessions/"+id+"/cancellation",body).with(r -> {r.removeHeader("Idempotency-Key");r.addHeader("Idempotency-Key",key);return r;})).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertThat(repeat).isEqualTo(first);
        assertThat(session(id).at("/counters/booked").asInt()).isZero();assertThat(session(id).at("/cancellation/affectedBookings").asInt()).isEqualTo(4);assertThat(session(id).at("/cancellation/affectedWaitlist").asInt()).isEqualTo(2);
        assertThat(events("PackRefunded")).isEqualTo(2);assertThat(events("ClassCancelledByClub")).isEqualTo(1);assertThat(doubles.activeBookings(id)).isEmpty();assertThat(doubles.liveWaitlist(id)).isEmpty();assertThat(doubles.holds).doesNotContainKey(id);
        // 6 dogs × (APP + EMAIL + SMS to each of 2 phones) + the instructor (APP + EMAIL) + the admin (APP); a second dispatch adds nothing.
        dispatcher.dispatch();assertThat(notifications("N-08a")).hasSize(27);dispatcher.dispatch();assertThat(notifications("N-08a")).hasSize(27);
        // COMM-06 (owner decision of 13 Nov 2026): 06:00 in Madrid is inside the SMS quiet hours (22:00–08:00): the 12 SMS wait for
        // 08:00 (06:00 UTC), nothing sent before, and then go.
        var queued=notifications("N-08a").stream().filter(n -> n.getString("channel").equals("SMS")).toList();assertThat(queued).hasSize(12).allSatisfy(n -> {
            assertThat(n.getString("status")).isEqualTo("QUEUED");assertThat(n.getString("lastError")).isEqualTo(com.agilityhub.core.clubs.messaging.domain.SmsQuietHours.QUIET);});
        clock.setInstant(Instant.parse("2026-08-24T06:00:00Z"));
        try (var tenant = TenantContext.open(CLUB)) { notificationDispatcher.dispatch(queued.stream().map(n -> n.getString("_id")).distinct().toList()); }
        var sms=notifications("N-08a").stream().filter(n -> n.getString("channel").equals("SMS")).toList();assertThat(sms).hasSize(12).allSatisfy(n -> {assertThat(n.getString("status")).isEqualTo("SENT");assertThat(n.getString("body").length()).isLessThanOrEqualTo(160);assertThat(n.getString("target")).startsWith("+");});
        var english=((FakeEmailSender)sender).messages().stream().filter(m -> m.to().equals("student-0@example.test")).findFirst().orElseThrow();
        // R-11-05: the class is the next day of the club, so «Tomorrow» (capitalised), in the recipient's language.
        assertThat(english.text()).contains("D and up","Tomorrow","Rain: please choose another class.");audit(AuditAction.CLASS_CANCELLED);
    }
    @Test void T_06_14_deletedDraftApplicantAndSmsOffAreDistinctDeliveryCases() throws Exception {
        modules(Module.WAITLIST);String id=session("2026-08-25","18:00",null);validate(id);audience(id,1,1);
        person("student-0",null,"Applicant",Role.MEMBER,"es");ok("POST","/class-sessions/"+id+"/cancellation",Map.of("reason","DELETED","adminText","Maintenance"));dispatcher.dispatch();
        assertThat(notifications("N-08a").stream().filter(n -> n.getString("channel").equals("SMS"))).allSatisfy(n -> assertThat(n.getString("status")).isEqualTo("SKIPPED_MODULE_OFF"));
        assertThat(events("PackRefunded")).isZero();long delivered=notifications("N-08a").size();String draft=session("2026-09-01","18:00",null);
        ok("POST","/class-sessions/"+draft+"/cancellation",Map.of("reason","DELETED"));dispatcher.dispatch();assertThat(notifications("N-08a")).hasSize((int)delivered);
        error("POST","/class-sessions/"+draft+"/cancellation",Map.of("reason","DELETED"),ErrorCode.INVALID_STATE);patch(draft,Map.of("notes","Keep history"));
        error("PATCH","/class-sessions/"+draft,Map.of("version",session(draft).path("version").asLong(),"capacity",3),ErrorCode.INVALID_STATE);
    }
    /**
     * PLAN-02 (owner decision, 13-11-2026), R-06-10: the ADMIN's cancellation is refused with 409 INVALID_STATE once the class has
     * started, at its start, while it runs and after its end (still ACTIVE inside classes.finishGraceMinutes), for CLUB_MANUAL and
     * DELETED alike, a draft included; nothing changes (state, bookings, waiting list, holds, events). One second before the
     * start it is still cancelled.
     */
    @Test void PLAN_02_theAdminCannotCancelOrDeleteAClassOnceItHasStarted() throws Exception {
        modules(Module.WAITLIST,Module.PACKS);String id=session("2026-08-25","18:00","plan-ring");validate(id);audience(id,2,1);
        String draft=session("2026-09-01","18:00",null);assertThat(session(draft).path("state").asText()).isEqualTo("DRAFT");
        var body=Map.of("reason","CLUB_MANUAL","adminText","Rain: please choose another class.");
        for(String at:List.of("2026-08-25T16:00:00Z","2026-08-25T16:30:00Z","2026-08-25T17:10:00Z")) {
            clock.setInstant(Instant.parse(at));
            error("POST","/class-sessions/"+id+"/cancellation",body,ErrorCode.INVALID_STATE);
            error("POST","/class-sessions/"+id+"/cancellation",Map.of("reason","DELETED","adminText","Maintenance"),ErrorCode.INVALID_STATE);
        }
        assertThat(session(id).path("state").asText()).isEqualTo("ACTIVE");assertThat(session(id).at("/counters/booked").asInt()).isEqualTo(2);
        assertThat(doubles.activeBookings(id)).hasSize(2);assertThat(doubles.liveWaitlist(id)).hasSize(1);assertThat(doubles.holds.get(id)).hasSize(2);
        assertThat(events("ClassCancelledByClub")).isZero();assertThat(events("PackRefunded")).isZero();
        clock.setInstant(Instant.parse("2026-08-25T15:59:59Z"));
        assertThat(ok("POST","/class-sessions/"+id+"/cancellation",body).path("state").asText()).isEqualTo("CANCELLED");
        assertThat(events("ClassCancelledByClub")).isEqualTo(1);assertThat(doubles.activeBookings(id)).isEmpty();
        clock.setInstant(Instant.parse("2026-09-01T16:00:00Z"));
        error("POST","/class-sessions/"+draft+"/cancellation",Map.of("reason","DELETED"),ErrorCode.INVALID_STATE);
        assertThat(session(draft).path("state").asText()).isEqualTo("DRAFT");
    }
    /**
     * SCH-01 (owner request, 12-11-2026): an ADMIN restores a future class the club cancelled. It is ACTIVE again with no
     * cancellation and counters {0, 0}; the bookings and the waiting list stay cancelled and nobody is notified; one
     * ClassSessionUpdated and one CLASS_RESTORED entry. Refused: a class that is not CANCELLED (a repeat included), a DELETED one,
     * a started one (INVALID_STATE), the ring taken by another class (CLASS_CONFLICT), by a block (RING_BLOCKED) or by a training
     * booking, which stays (RING_HAS_BOOKINGS); and any role but ADMIN.
     */
    @Test @AuditCovers(AuditAction.CLASS_RESTORED)
    void SCH_01_anAdminRestoresAFutureCancelledClassWithoutItsBookingsNoticesOrAnOccupiedRing() throws Exception {
        modules(Module.SMS,Module.WAITLIST,Module.FREE_TRAINING);String id=session("2026-08-25","18:00","plan-ring");validate(id);audience(id,2,1);
        error("POST","/class-sessions/"+id+"/restoration",Map.of(),ErrorCode.INVALID_STATE);
        ok("POST","/class-sessions/"+id+"/cancellation",Map.of("reason","CLUB_MANUAL","adminText","Rain: please choose another class."));
        for(String role:List.of("INSTRUCTOR","MEMBER")) {
            mvc.perform(call("POST","/class-sessions/"+id+"/restoration",Map.of()).with(jwt().jwt(j -> j.claim("clubId",CLUB)).authorities(() -> "ROLE_"+role))).andExpect(status().isForbidden());
        }
        String other=session("2026-08-25","18:30","plan-ring");
        error("POST","/class-sessions/"+id+"/restoration",Map.of(),ErrorCode.CLASS_CONFLICT);
        ok("POST","/class-sessions/"+other+"/cancellation",Map.of("reason","DELETED"));
        String block=ok("POST","/ring-blocks",blockBody("2026-08-25T16:30:00Z","2026-08-25T17:00:00Z")).path("id").asText();
        error("POST","/class-sessions/"+id+"/restoration",Map.of(),ErrorCode.RING_BLOCKED);
        ok("POST","/ring-blocks/"+block+"/cancellation",Map.of());
        var from=Instant.parse("2026-08-25T16:00:00Z");doubles.training.add(new TrainingConflictPort.Booking("training-a","plan-ring",from,from.plusSeconds(1800),"Example","Dog"));
        error("POST","/class-sessions/"+id+"/restoration",Map.of(),ErrorCode.RING_HAS_BOOKINGS);assertThat(doubles.training).hasSize(1);
        assertThat(session(id).path("state").asText()).isEqualTo("CANCELLED");assertThat(events("ClassSessionUpdated")).isZero();
        doubles.training.clear();
        dispatcher.dispatch();long notices=mongo.count(Query.query(Criteria.where("clubId").is(CLUB)),"notifications");assertThat(notices).as("the cancellation's N-08a").isPositive();
        var restored=ok("POST","/class-sessions/"+id+"/restoration",Map.of());
        assertThat(restored.path("state").asText()).isEqualTo("ACTIVE");assertThat(restored.path("cancellation").isNull() || restored.path("cancellation").isMissingNode()).isTrue();
        assertThat(restored.at("/counters/booked").asInt()).isZero();assertThat(restored.at("/counters/waiting").asInt()).isZero();
        assertThat(doubles.cancelled).contains(id);assertThat(doubles.activeBookings(id)).isEmpty();assertThat(doubles.liveWaitlist(id)).isEmpty();
        assertThat(events("ClassSessionUpdated")).isEqualTo(1);dispatcher.dispatch();
        assertThat(mongo.count(Query.query(Criteria.where("clubId").is(CLUB)),"notifications")).as("nobody is notified").isEqualTo(notices);
        var entry=mongo.findOne(Query.query(Criteria.where("clubId").is(CLUB).and("action").is("CLASS_RESTORED").and("entityId").is(id)),Document.class,"audit_entries");
        assertThat(entry).as("the CLASS_RESTORED entry").isNotNull();
        assertThat(entry.getList("changes",Document.class)).anySatisfy(change -> {
            assertThat(change.getString("path")).isEqualTo("state");assertThat(change.get("before")).hasToString("CANCELLED");assertThat(change.get("after")).hasToString("ACTIVE");});
        error("POST","/class-sessions/"+id+"/restoration",Map.of(),ErrorCode.INVALID_STATE);
        String deleted=session("2026-08-26","18:00",null);ok("POST","/class-sessions/"+deleted+"/cancellation",Map.of("reason","DELETED"));
        error("POST","/class-sessions/"+deleted+"/restoration",Map.of(),ErrorCode.INVALID_STATE);
        String started=session("2026-08-27","18:00",null);ok("POST","/class-sessions/"+started+"/cancellation",Map.of("reason","CLUB_MANUAL"));
        clock.setInstant(Instant.parse("2026-08-27T16:00:00Z"));
        error("POST","/class-sessions/"+started+"/restoration",Map.of(),ErrorCode.INVALID_STATE);
        assertThat(session(started).path("state").asText()).isEqualTo("CANCELLED");
    }
    Map<String,Object> blockBody(String from,String to) { return new LinkedHashMap<>(Map.of("ringId","plan-ring","from",from,"to",to,"kind","BLOCK","reason","MAINTENANCE","note","Private maintenance note")); }
    @Test @AuditCovers({AuditAction.RING_BLOCK_CREATED,AuditAction.RING_BLOCK_CANCELLED})
    void T_06_16_T_06_32_ringBlockLifecycleConflictsTimeRulesRolesAndRedaction() throws Exception {
        modules(Module.FREE_TRAINING);var body=blockBody("2026-08-25T14:10:00Z","2026-08-25T14:40:00Z");
        var block=mapper.readTree(mvc.perform(call("POST","/ring-blocks",body).with(jwt().jwt(j -> j.subject("teacher").claim("clubId",CLUB)).authorities(() -> "ROLE_INSTRUCTOR"))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsByteArray());
        String id=block.path("id").asText();error("POST","/ring-blocks",body,ErrorCode.RING_BLOCK_CONFLICT);
        var grid=memberGrid("2026-08-25",false);assertThat(grid.toString()).contains("OCCUPIED","MAINTENANCE").doesNotContain("note","createdByName","blockId");
        var memberList=mapper.readTree(mvc.perform(call("GET","/ring-blocks?filter=state:eq:ACTIVE",null).with(jwt().jwt(j -> j.claim("clubId",CLUB)).authorities(() -> "ROLE_MEMBER"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
        assertThat(memberList.toString()).doesNotContain("note","createdByName");assertThat(memberList.path("items")).hasSize(1);
        ok("PATCH","/ring-blocks/"+id,Map.of("version",block.path("version").asLong(),"from","2026-08-25T15:10:00Z","to","2026-08-25T15:40:00Z","kind","RESERVATION","reason","PRIVATE_CLASS"));
        error("PATCH","/ring-blocks/"+id,Map.of("version",block.path("version").asLong()),ErrorCode.STALE_VERSION);
        assertThat(memberGrid("2026-08-25",false).toString()).contains("17:10");assertThat(events("RingBlockUpdated")).isEqualTo(1);
        error("POST","/ring-blocks",blockBody("2026-08-25T14:10:00Z","2026-08-25T14:30:00Z"),ErrorCode.INVALID_TIME_RANGE);
        error("POST","/ring-blocks",blockBody("2026-08-25T14:05:00Z","2026-08-25T14:40:00Z"),ErrorCode.INVALID_SLOT_GRANULARITY);
        error("POST","/ring-blocks",blockBody("2026-08-25T04:00:00Z","2026-08-25T05:00:00Z"),ErrorCode.OUTSIDE_OPENING_HOURS);
        error("POST","/ring-blocks",blockBody("2026-08-23T14:00:00Z","2026-08-23T15:00:00Z"),ErrorCode.VALIDATION_ERROR);
        error("POST","/ring-blocks",blockBody("2026-12-23T14:00:00Z","2026-12-23T15:00:00Z"),ErrorCode.VALIDATION_ERROR);
        var invalid=new LinkedHashMap<>(body);invalid.put("reason","PRIVATE_CLASS");error("POST","/ring-blocks",invalid,ErrorCode.VALIDATION_ERROR);
        invalid.put("kind","RESERVATION");invalid.put("reason","MAINTENANCE");error("POST","/ring-blocks",invalid,ErrorCode.VALIDATION_ERROR);
        invalid=new LinkedHashMap<>(body);invalid.put("ringId","foreign");error("POST","/ring-blocks",invalid,ErrorCode.NOT_FOUND);
        invalid=new LinkedHashMap<>(body);invalid.put("reason","ACTIVITY");error("POST","/ring-blocks",invalid,ErrorCode.VALIDATION_ERROR);
        String session=session("2026-08-25","18:00","plan-ring");
        error("POST","/ring-blocks",blockBody("2026-08-25T16:00:00Z","2026-08-25T17:00:00Z"),ErrorCode.RING_BLOCK_CONFLICT);
        error("POST","/class-sessions",Map.of("date","2026-08-25","startTime","17:10","endTime","17:40","ringId","plan-ring","instructorIds",List.of("plan-instructor"),"levelIds",List.of("plan-level-B")),ErrorCode.RING_BLOCKED);
        clock.setInstant(Instant.parse("2026-08-25T15:10:00Z"));error("PATCH","/ring-blocks/"+id,Map.of("version",1),ErrorCode.INVALID_STATE);
        ok("POST","/ring-blocks/"+id+"/cancellation",Map.of());error("POST","/ring-blocks/"+id+"/cancellation",Map.of(),ErrorCode.INVALID_STATE);
        audit(AuditAction.RING_BLOCK_CREATED);audit(AuditAction.RING_BLOCK_CANCELLED);
    }
    /**
     * E5-T24 step 4 (S14 §3 and CATALEG_ESDEVENIMENTS, amended 26-09; review E5-T22 #1): an instructor's audited action is stored
     * with `origin = BACKOFFICE` and `actorRole = INSTRUCTOR`; the event envelope keeps `INSTRUCTOR` (S08 R-08-19 routes on it).
     */
    @Test @AuditCovers(AuditAction.RING_BLOCK_CREATED)
    void R_14_09_anInstructorsAuditedActionIsStoredBackofficeAndItsEventKeepsInstructor() throws Exception {
        modules(Module.FREE_TRAINING);
        // The authority a real token gives (SimpleGrantedAuthority), from which the request's origin is INSTRUCTOR (CurrentUserFilter).
        var block=mapper.readTree(mvc.perform(call("POST","/ring-blocks",blockBody("2026-08-25T14:10:00Z","2026-08-25T14:40:00Z"))
                .with(jwt().jwt(j -> j.subject("teacher").claim("clubId",CLUB)).authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_INSTRUCTOR"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsByteArray());
        var audit=mongo.findOne(Query.query(Criteria.where("clubId").is(CLUB).and("action").is("RING_BLOCK_CREATED").and("entityId").is(block.path("id").asText())),Document.class,"audit_entries");
        assertThat(audit).as("the audit entry").isNotNull();
        assertThat(audit.getString("origin")).isEqualTo("BACKOFFICE");assertThat(audit.getString("actorRole")).isEqualTo("INSTRUCTOR");
        var event=mongo.findOne(Query.query(Criteria.where("clubId").is(CLUB).and("type").is("RingBlockCreated")),Document.class,"domain_events");
        assertThat(event).as("the outbox event").isNotNull();assertThat(event.getString("origin")).isEqualTo("INSTRUCTOR");
    }
    /** T-06-16 and INC-09: the ring-block and the class-session routes answer RING_HAS_BOOKINGS with the published details. */
    @Test void T_06_16_trainingConflictsCancelAtomicallyOnlyForAdmin() throws Exception {
        modules(Module.FREE_TRAINING);var from=Instant.parse("2026-08-25T16:00:00Z");
        doubles.training.add(new TrainingConflictPort.Booking("training-a","plan-ring",from,from.plusSeconds(1800),"Example","Dog"));
        var body=blockBody(from.toString(),from.plusSeconds(3600).toString());error("POST","/ring-blocks",body,ErrorCode.RING_HAS_BOOKINGS);
        body.put("cancelBookings",true);mvc.perform(call("POST","/ring-blocks",body).with(jwt().jwt(j -> j.claim("clubId",CLUB)).authorities(() -> "ROLE_INSTRUCTOR"))).andExpect(status().isForbidden());
        doubles.fail=true;mvc.perform(call("POST","/ring-blocks",body)).andExpect(status().isInternalServerError());doubles.fail=false;
        assertThat(doubles.training).hasSize(1);assertThat(ok("GET","/ring-blocks",null).path("items")).isEmpty();
        ok("POST","/ring-blocks",body);assertThat(doubles.training).isEmpty();
        doubles.training.add(new TrainingConflictPort.Booking("training-b","plan-ring",from.plusSeconds(7200),from.plusSeconds(9000),"Example","Dog"));
        var classBody=new LinkedHashMap<String,Object>(Map.of("date","2026-08-25","startTime","20:00","endTime","21:00","ringId","plan-ring","instructorIds",List.of("plan-instructor"),"levelIds",List.of("plan-level-B")));
        error("POST","/class-sessions",classBody,ErrorCode.RING_HAS_BOOKINGS);classBody.put("cancelBookings",true);ok("POST","/class-sessions",classBody);assertThat(doubles.training).isEmpty();
    }
    @Test void T_06_16_activitySyncJoinsCallerTransactionMovesAndCancelsWithFullRollback() throws Exception {
        modules(Module.ACTIVITIES,Module.FREE_TRAINING,Module.PACKS);String id=session("2026-08-25","18:00","plan-ring");validate(id);audience(id,1,0);
        var from=Instant.parse("2026-08-25T16:00:00Z");var request=new ActivityBlockRequest("activity-1",List.of("plan-ring"),from,from.plusSeconds(3600),"admin-account");
        try(var tenant=TenantContext.open(CLUB)) {
            assertThat(blocks.conflictsFor(request).conflicts()).hasSize(1);
            assertThatThrownBy(() -> blocks.syncForActivity(request,new RingBlockService.Options(false,false,null))).isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
            staff(() -> {
                assertThatThrownBy(() -> tx.executeWithoutResult(t -> blocks.syncForActivity(request,new RingBlockService.Options(false,false,null)))).isInstanceOf(ApiException.class);
                assertThatThrownBy(() -> tx.executeWithoutResult(t -> blocks.syncForActivity(request,new RingBlockService.Options(false,true,null)))).isInstanceOfSatisfying(ApiException.class,e -> assertThat(e.code()).isEqualTo(ErrorCode.ADMIN_TEXT_REQUIRED));
                assertThatThrownBy(() -> tx.executeWithoutResult(t -> { blocks.syncForActivity(request,new RingBlockService.Options(false,true,"Activity"));throw new IllegalStateException("rollback"); })).isInstanceOf(IllegalStateException.class);
                assertThat(sessions.findById(id).orElseThrow().state()).isEqualTo(ClassState.ACTIVE);assertThat(doubles.activeBookings(id)).hasSize(1);
                tx.executeWithoutResult(t -> blocks.syncForActivity(request,new RingBlockService.Options(false,true,"Activity")));
                tx.executeWithoutResult(t -> blocks.syncForActivity(request,new RingBlockService.Options(false,false,null)));
            });
        }
        var block=ok("GET","/ring-blocks",null).at("/items/0");String blockId=block.path("id").asText();assertThat(events("RingBlockCreated")).isEqualTo(1);
        error("PATCH","/ring-blocks/"+blockId,Map.of("version",0),ErrorCode.RING_BLOCK_MANAGED_BY_ACTIVITY);error("POST","/ring-blocks/"+blockId+"/cancellation",Map.of(),ErrorCode.RING_BLOCK_MANAGED_BY_ACTIVITY);
        assertThat(memberGrid("2026-08-25",false).toString()).contains("ACTIVITY","Example activity");
        try(var tenant=TenantContext.open(CLUB)) {
            staff(() -> tx.executeWithoutResult(t -> blocks.syncForActivity(new ActivityBlockRequest("activity-1",List.of("plan-ring"),from.plusSeconds(3600),from.plusSeconds(7200),"admin-account"),new RingBlockService.Options(false,false,null))));
            assertThat(events("RingBlockUpdated")).isEqualTo(1);
            staff(() -> tx.executeWithoutResult(t -> blocks.syncForActivity(new ActivityBlockRequest("activity-1",List.of(),from,from.plusSeconds(3600),"admin-account"),new RingBlockService.Options(false,false,null))));
            tx.executeWithoutResult(t -> blocks.cancelForActivity("activity-1"));
        }
        assertThat(ok("GET","/ring-blocks/"+blockId,null).path("state").asText()).isEqualTo("CANCELLED");
    }
    static void staff(Runnable action) {
        var context=org.springframework.security.core.context.SecurityContextHolder.getContext();var before=context.getAuthentication();
        context.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("admin","",List.of(() -> "ROLE_ADMIN")));
        try {action.run();} finally {context.setAuthentication(before);}
    }
    @Test void T_06_17_T_06_35_T_06_36_gridVisibilityModulesNoRingAndForeignTenant() throws Exception {
        modules(Module.FREE_TRAINING,Module.WAITLIST,Module.COURSES,Module.ACTIVITIES);
        String id=session("2026-08-25","18:00",null);validate(id);String draft=session("2026-09-01","18:00","plan-ring");
        counts(id,1,2);assertThat(memberGrid("2026-08-25",false).at("/rows/0/cells/0/instructorName").isMissingNode()).isTrue();
        assertThat(memberGrid("2026-08-25",true).at("/rows/0/cells/0/instructorName").asText()).isEqualTo("plan-instructor");
        clock.setInstant(Instant.parse("2026-08-24T17:00:00Z"));assertThat(memberGrid("2026-08-25",false).at("/rows/0/cells/0/instructorName").asText()).isEqualTo("plan-instructor");
        clock.setInstant(Instant.parse("2026-08-24T04:00:00Z"));parameter("bookings.showInstructorHoursBefore",0,"int");assertThat(memberGrid("2026-08-25",false).at("/rows/0/cells/0/instructorName").asText()).isEqualTo("plan-instructor");
        assertThat(memberGrid("2026-08-25",true).path("columns")).hasSize(2);assertThat(memberGrid("2026-08-26",true).path("rows")).isEmpty();assertThat(memberGrid("2026-08-26",true).path("columns")).hasSize(1);
        // E5-T15: the column of the classes without a ring keeps the short label «Sense» (D3b); the D1 rows say «Sense pista».
        assertThat(memberGrid("2026-08-25",true).at("/columns/1/shortName").asText()).isEqualTo("Sense");
        assertThat(memberGrid("2026-08-25",true).at("/columns/1/name").asText()).isEqualTo("Sense");
        try(var tenant=TenantContext.open(CLUB)) {
            assertThat(dashboardRisk.rows(CLUB,LocalDate.of(2026,8,24))).filteredOn(r -> r.id().equals(id)).singleElement()
                    .satisfies(r -> assertThat(r.ringName().values()).containsExactly(Map.entry("ca","Sense pista"),Map.entry("es","Sin pista"),Map.entry("en","No ring")));
        }
        var from=Instant.parse("2026-08-25T08:00:00Z");doubles.training.add(new TrainingConflictPort.Booking("training","plan-ring",from,from.plusSeconds(1800),"Private guide","Private dog"));
        var member=memberGrid("2026-08-25",false);assertThat(member.toString()).contains("OCCUPIED","TRAINING").doesNotContain("Private","occupancy","who","trainingBookingIds","trainingDogIds");
        assertThat(memberGrid("2026-08-25",true).toString()).contains("Private guide","trainingBookingIds","trainingDogIds","dog-training","waiting");
        mvc.perform(call("GET","/class-sessions/"+id,null).with(jwt().jwt(j -> j.claim("clubId",CLUB)).authorities(() -> "ROLE_MEMBER"))).andExpect(status().isOk()).andExpect(jsonPath("$.freeSeats").value(4)).andExpect(jsonPath("$.notes").doesNotExist()).andExpect(jsonPath("$.counters").doesNotExist());
        mvc.perform(call("GET","/class-sessions/"+draft,null).with(jwt().jwt(j -> j.claim("clubId",CLUB)).authorities(() -> "ROLE_MEMBER"))).andExpect(status().isNotFound());
        String active=session("2026-08-25","20:00","plan-ring");ok("POST","/class-sessions/"+active+"/cancellation",Map.of("reason","CLUB_MANUAL"));
        assertThat(memberGrid("2026-08-25",false).toString()).doesNotContain("CANCELLED");assertThat(memberGrid("2026-08-25",true).toString()).contains("CANCELLED");
        modules();var noModules=memberGrid("2026-08-25",true);assertThat(noModules.toString()).doesNotContain("waiting","TRAINING","placementId","activeSetupId");
        var body=blockBody("2026-08-26T14:00:00Z","2026-08-26T15:00:00Z");body.put("kind","RESERVATION");body.put("reason","PRIVATE_CLASS");error("POST","/ring-blocks",body,ErrorCode.MODULE_DISABLED);
        var foreign=mvc.perform(call("GET","/day-grid?date=2026-08-25",null).with(r -> {r.removeHeader("Host");r.addHeader("Host","other.planning.example.test");return r;}).with(jwt().jwt(j -> j.claim("clubId",OTHER)).authorities(() -> "ROLE_MEMBER"))).andExpect(status().isOk()).andReturn().getResponse();assertThat(foreign.getContentAsString()).doesNotContain(id,"Private");
    }
    /**
     * E5-T15 (web E4-W03 question 3): the staff detail of `GET /class-sessions/{id}` names the instructors (in
     * `instructorIds` order) and carries the ring, `null` without one; the write answers and the member view are unchanged.
     */
    @Test void T_06_20_theStaffDetailOfAClassNamesItsInstructorsAndCarriesItsRing() throws Exception {
        parameter("classes.maxInstructorsPerClass",2,"int");
        var body=new LinkedHashMap<String,Object>(); body.put("date","2026-08-25"); body.put("startTime","18:00"); body.put("endTime","19:00"); body.put("ringId","plan-ring");
        body.put("instructorIds",List.of("plan-instructor-2","plan-instructor")); body.put("levelIds",List.of("plan-level-D"));
        var created=ok("POST","/class-sessions",body); String id=created.path("id").asText();
        assertThat(created.has("instructorNames")).as("only the detail").isFalse(); assertThat(created.has("ring")).isFalse();
        var detail=session(id);
        assertThat(detail.path("instructorNames")).extracting(JsonNode::asText).containsExactly("plan-instructor-2","plan-instructor");
        assertThat(detail.path("ring").path("id").asText()).isEqualTo("plan-ring");
        assertThat(detail.path("ring").path("name").asText()).isEqualTo("Example"); assertThat(detail.path("ring").path("color").asText()).isEqualTo("#112233");
        // ClassSession is shared with the calendar (attendanceStatus) and COURSES (placementId): the schema, not every property.
        assertThat(com.agilityhub.core.support.SnapshotSchemas.violations(detail,"ClassSession")).as(detail.toString()).isEmpty();
        body.put("ringId",null); body.put("startTime","20:00"); body.put("endTime","21:00"); body.put("instructorIds",List.of("plan-instructor"));
        var ringless=session(ok("POST","/class-sessions",body).path("id").asText());
        assertThat(ringless.has("ring")).as("always sent in the detail").isTrue(); assertThat(ringless.path("ring").isNull()).isTrue();
        assertThat(ringless.path("instructorNames")).extracting(JsonNode::asText).containsExactly("plan-instructor");
        assertThat(com.agilityhub.core.support.SnapshotSchemas.violations(ringless,"ClassSession")).as(ringless.toString()).isEmpty();
        var patched=ok("PATCH","/class-sessions/"+id,Map.of("version",detail.path("version").asLong(),"notes","Example note"));
        assertThat(patched.has("instructorNames")).isFalse(); assertThat(patched.has("ring")).isFalse();
        validate(id);
        var member=mapper.readTree(mvc.perform(call("GET","/class-sessions/"+id,null).with(jwt().jwt(j -> j.claim("clubId",CLUB)).authorities(() -> "ROLE_MEMBER")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(member.has("instructorNames")).isFalse(); assertThat(member.path("ring").path("name").asText()).isEqualTo("Example");
    }
    @Test void T_06_23_T_06_24_validationPatchAndCancellationRacesSerializeWithoutDrafts() throws Exception {
        String id=session("2026-08-25","18:00","plan-ring"),week=session(id).path("weekId").asText();long version=session(id).path("version").asLong();
        try(var pool=Executors.newFixedThreadPool(2)) {
            var latch=new CountDownLatch(1);var validation=pool.submit(() -> {latch.await();return mvc.perform(call("POST","/weeks/"+week+"/validation",Map.of())).andReturn().getResponse().getStatus();});
            var patch=pool.submit(() -> {latch.await();return mvc.perform(call("PATCH","/class-sessions/"+id,Map.of("version",version,"notes","Concurrent"))).andReturn().getResponse().getStatus();});
            latch.countDown();assertThat(validation.get(30,TimeUnit.SECONDS)).isEqualTo(200);assertThat(patch.get(30,TimeUnit.SECONDS)).isIn(200,409);
            assertThat(session(id).path("state").asText()).isEqualTo("ACTIVE");
            var cancelLatch=new CountDownLatch(1);var futures=java.util.stream.IntStream.range(0,2).mapToObj(i -> pool.submit(() -> {cancelLatch.await();return mvc.perform(call("POST","/class-sessions/"+id+"/cancellation",Map.of("reason","CLUB_MANUAL"))).andReturn().getResponse().getStatus();})).toList();
            cancelLatch.countDown();assertThat(List.of(futures.get(0).get(30,TimeUnit.SECONDS),futures.get(1).get(30,TimeUnit.SECONDS))).containsExactlyInAnyOrder(200,409);
        }
        assertThat(events("ClassCancelledByClub")).isEqualTo(1);
    }
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean com.agilityhub.core.clubs.catalogs.application.PlanningCatalogAccess catalogLocks;
    Instant startsAt(String date,String time) { return LocalDateTime.of(LocalDate.parse(date),LocalTime.parse(time)).atZone(ZoneId.of(configs.get(CLUB).club().timeZone())).toInstant(); }
    java.util.List<String> draftsOfValidatedWeeks() {
        var validated=mongo.find(Query.query(Criteria.where("clubId").is(CLUB).and("state").is("VALIDATED")),Document.class,"weeks").stream().map(w -> w.getString("_id")).toList();
        return mongo.find(Query.query(Criteria.where("clubId").is(CLUB).and("state").is("DRAFT").and("weekId").in(validated)),Document.class,"class_sessions").stream().map(c -> c.getString("_id")).toList();
    }
    /**
     * T-06-23 (E5-T28 step 5, A4-01): a class created while its week is validated, in both orders. The scheduling writes also
     * meet on the catalogs' write locks (`PlanningContext.lockReferences`); this test switches those off, so the week's own
     * guard is the only one: a DRAFT class writes its week, so the create and the validation conflict and one runs again.
     */
    @Test void T_06_23_aClassCreatedWhileItsWeekIsValidatedIsNeverALooseDraft() throws Exception {
        org.mockito.Mockito.doNothing().when(catalogLocks).lockReferences();
        // (1) The create has read the PENDING week when the validation commits: its retry sees the VALIDATED week.
        String first=session("2026-08-25","18:00","plan-ring"),week=session(first).path("weekId").asText();
        doubles.hold(startsAt("2026-08-25","20:00"));
        try(var pool=Executors.newSingleThreadExecutor()) {
            var body=new LinkedHashMap<String,Object>(Map.of("date","2026-08-25","startTime","20:00","endTime","21:00","ringId","plan-ring","instructorIds",List.of("plan-instructor"),"levelIds",List.of("plan-level-D")));
            var created=pool.submit(() -> mvc.perform(call("POST","/class-sessions",body)).andReturn().getResponse());
            doubles.awaitHeld();
            assertThat(ok("POST","/weeks/"+week+"/validation",Map.of()).path("validatedClassIds")).extracting(JsonNode::asText).containsExactly(first);
            doubles.release();
            var response=created.get(30,TimeUnit.SECONDS);assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(201);
            assertThat(session(mapper.readTree(response.getContentAsString()).path("id").asText()).path("state").asText()).isEqualTo("ACTIVE");
        }
        assertThat(draftsOfValidatedWeeks()).isEmpty();
        // (2) The validation has read the week's drafts when the create commits: its retry validates the new draft too.
        String early=session("2026-09-01","18:00","plan-ring"),next=session(early).path("weekId").asText();
        doubles.hold(startsAt("2026-09-01","18:00"));
        try(var pool=Executors.newSingleThreadExecutor()) {
            var validation=pool.submit(() -> mvc.perform(call("POST","/weeks/"+next+"/validation",Map.of())).andReturn().getResponse());
            doubles.awaitHeld();
            String late=session("2026-09-01","20:00","plan-ring");
            doubles.release();
            var response=validation.get(30,TimeUnit.SECONDS);assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
            assertThat(mapper.readTree(response.getContentAsString()).path("validatedClassIds")).extracting(JsonNode::asText).containsExactlyInAnyOrder(early,late);
            assertThat(session(late).path("state").asText()).isEqualTo("ACTIVE");
        }
        assertThat(draftsOfValidatedWeeks()).isEmpty();
    }
    /**
     * T-06-23 (E5-T28 step 5): a VALIDATED week that still holds a DRAFT class (written before step 5) validates it again;
     * round 2: that validation writes its WEEK_VALIDATED entry (T-14-12, R-14-09).
     */
    @Test void T_06_23_T_14_12_aValidatedWeekWithALooseDraftIsValidatedAgainAuditedAndKeepsItsValidatedAt() throws Exception {
        String id=session("2026-08-25","18:00","plan-ring"),week=session(id).path("weekId").asText();validate(id);
        var validatedAt=mongo.findById(week,Document.class,"weeks").get("validatedAt");long events=events("WeekValidated"),audits=mongo.count(Query.query(Criteria.where("clubId").is(CLUB).and("action").is("WEEK_VALIDATED")),"audit_entries");
        clock.setInstant(clock.instant().plusSeconds(600));
        String loose=session("2026-08-25","20:00","plan-ring");
        mongo.updateFirst(Query.query(Criteria.where("_id").is(loose)),new Update().set("state","DRAFT"),"class_sessions");
        assertThat(draftsOfValidatedWeeks()).containsExactly(loose);
        assertThat(ok("POST","/weeks/"+week+"/validation",Map.of()).path("validatedClassIds")).extracting(JsonNode::asText).containsExactly(loose);
        assertThat(session(loose).path("state").asText()).isEqualTo("ACTIVE");assertThat(draftsOfValidatedWeeks()).isEmpty();
        var stored=mongo.findById(week,Document.class,"weeks");
        assertThat(stored.getString("state")).isEqualTo("VALIDATED");assertThat(stored.get("validatedAt")).isEqualTo(validatedAt);
        assertThat(events("WeekValidated")).isEqualTo(events+1);
        // Round 2 (review #4, S14 R-14-09/10): the re-validation is audited like the first one; WEEK_VALIDATED is an event
        // action, so its entry is written although the week's audited fields (state, validatedAt/By) did not change.
        var entries=mongo.find(Query.query(Criteria.where("clubId").is(CLUB).and("action").is("WEEK_VALIDATED").and("entityId").is(week)).with(org.springframework.data.domain.Sort.by("at")),Document.class,"audit_entries");
        assertThat(entries).hasSize((int)(audits+1));
        var again=entries.getLast();
        assertThat(again.getList("changes",Document.class)).isEmpty();assertThat(again.getString("entityType")).isEqualTo("Week");
        assertThat(again.getString("actorAccountId")).isNotBlank();assertThat(again.get("at",Date.class).toInstant()).isEqualTo(clock.instant());
        error("POST","/weeks/"+week+"/validation",Map.of(),ErrorCode.NOTHING_TO_VALIDATE);
    }
    @Test void T_06_09_finishedInstructorCorrectionKeepsTheClassAndDoesNotAnnounceAScheduleChange() throws Exception {
        String id = session("2026-08-25", "18:00", "plan-ring");
        validate(id);
        audience(id, 1, 0);
        try (var tenant = TenantContext.open(CLUB)) {
            var c = sessions.findById(id).orElseThrow();
            assertThat(service.finishEnded(c.endsAt().plusSeconds(900))).isEqualTo(1);
        }
        var before = mongo.findById(id, Document.class, "class_sessions");
        var saved = patch(id, Map.of("instructorIds", List.of("plan-instructor-2"), "notes", "Substitution"));
        assertThat(saved.path("state").asText()).isEqualTo("FINISHED");
        assertThat(saved.at("/instructorIds/0").asText()).isEqualTo("plan-instructor-2");
        var after = mongo.findById(id, Document.class, "class_sessions");
        for (var key : List.of("finishedAt", "startsAt", "endsAt", "capacity", "counters", "attendanceSummary", "levelIds", "ringId")) {
            assertThat(after.get(key)).as(key).isEqualTo(before.get(key));
        }
        dispatcher.dispatch();
        assertThat(notifications("N-08b")).isEmpty();
        long version = session(id).path("version").asLong();
        fieldError("PATCH", "/class-sessions/" + id, Map.of("version", version, "instructorIds", List.of("missing")), "instructorIds", "INVALID_VALUE");
        error("PATCH", "/class-sessions/" + id, Map.of("version", version, "instructorIds", List.of("plan-instructor"), "capacity", 4), ErrorCode.INVALID_STATE);
        error("PATCH", "/class-sessions/" + id, Map.of("version", version - 1, "instructorIds", List.of("plan-instructor")), ErrorCode.STALE_VERSION);
    }
    @Test void T_06_25_T_11_24_finishingGraceIsIdempotentAndRiskReviewReusesCancellationWithN08aToMembersOnly() throws Exception {
        String id=session("2026-08-25","18:00","plan-ring");validate(id);
        try(var tenant=TenantContext.open(CLUB)) {
            var c=sessions.findById(id).orElseThrow();assertThat(service.finishEnded(c.endsAt().plusSeconds(899))).isZero();assertThat(service.finishEnded(c.endsAt().plusSeconds(900))).isEqualTo(1);assertThat(service.finishEnded(c.endsAt().plusSeconds(900))).isZero();
        }
        assertThat(session(id).path("state").asText()).isEqualTo("FINISHED");patch(id,Map.of("notes","Finished notes"));assertThat(mongo.findById(id,Document.class,"class_sessions").get("finishedAt")).isNotNull();
        error("PATCH","/class-sessions/"+id,Map.of("version",session(id).path("version").asLong(),"capacity",3),ErrorCode.INVALID_STATE);
        String risk=session("2026-08-26","18:00","plan-ring");audience(risk,1,0);
        try(var tenant=TenantContext.open(CLUB)) { cancellations.cancel(risk,ClassCancellationReason.RISK_REVIEW,"Minimum not reached",null); }
        // S11 §7 / T-11-24: a RISK_REVIEW cancellation notifies the registrants only (the staff get N-17 from ClassAutoCancelled).
        dispatcher.dispatch();assertThat(notifications("N-08a")).isNotEmpty().allSatisfy(n -> assertThat(n.getString("audience")).isEqualTo("MEMBER"));
        assertThat(session(risk).at("/cancellation/reason").asText()).isEqualTo("RISK_REVIEW");
    }
    /**
     * INC-41 (E11-T13), S06 §3 `cancellation`, R-06-13: a class the risk review cancelled carries the club's review time,
     * `classes.riskReviewTime` (`HH:mm`, read when the view is), in the three staff views that carry the cancellation (the class,
     * the list row and the week calendar); a club's manual cancellation carries `reviewTime: null`. The time is the parameter's,
     * never a literal: the club here reviews at 08:15.
     */
    @Test void T_06_25_INC_41_aRiskReviewCancellationCarriesTheClubsReviewTimeAndAManualOneNone() throws Exception {
        parameter("classes.riskReviewTime","08:15","time");
        String risk=session("2026-08-26","18:00","plan-ring"),manual=session("2026-08-26","19:30","plan-ring");validate(risk);
        try(var tenant=TenantContext.open(CLUB)) {
            cancellations.cancel(risk,ClassCancellationReason.RISK_REVIEW,"Minimum not reached",null);
            cancellations.cancel(manual,ClassCancellationReason.CLUB_MANUAL,"Rain",null);
        }
        var detail=session(risk);
        assertThat(detail.at("/cancellation/reason").asText()).isEqualTo("RISK_REVIEW");
        assertThat(detail.at("/cancellation/reviewTime").asText()).isEqualTo("08:15").matches("^\\d{2}:\\d{2}$");
        // As RiskReviewJob cancels: by the system, so no account (the snapshot declares byAccountId nullable since E11-T13).
        assertThat(detail.at("/cancellation/byAccountId").isNull()).isTrue();
        assertThat(session(manual).path("cancellation").has("reviewTime")).isTrue();
        assertThat(session(manual).at("/cancellation/reviewTime").isNull()).isTrue();
        var rows=ok("GET","/class-sessions?filter=weekId:eq:"+detail.path("weekId").asText()+"&filter=state:eq:CANCELLED&fields=id,cancellation",null).path("items");
        var times=new java.util.HashMap<String,JsonNode>(); rows.forEach(row -> times.put(row.path("id").asText(),row.at("/cancellation/reviewTime")));
        assertThat(times.get(risk).asText()).isEqualTo("08:15");
        assertThat(times.get(manual).isNull()).isTrue();
        JsonNode calendarRisk=null;
        for(var c:ok("GET","/weeks/"+detail.path("weekId").asText()+"/calendar?filter=CANCELLED",null).path("classes")) if(c.path("id").asText().equals(risk)) calendarRisk=c;
        assertThat(calendarRisk).as("the week calendar lists the cancelled class").isNotNull();
        assertThat(calendarRisk.at("/cancellation/reviewTime").asText()).isEqualTo("08:15");
        assertThat(com.agilityhub.core.support.SnapshotSchemas.violations(detail,"ClassSession")).isEmpty();
        // The view reads the parameter in force: a later change shows the new time.
        parameter("classes.riskReviewTime","07:45","time");
        assertThat(session(risk).at("/cancellation/reviewTime").asText()).isEqualTo("07:45");
    }
    @Autowired com.agilityhub.core.clubs.dashboard.application.ports.RiskReviewSource dashboardRisk;
    @Autowired com.agilityhub.core.clubs.dashboard.application.ports.ClassOccupancyQuery occupancy;
    @Autowired FinishEndedCommand finishCommand;
    @Test void T_06_25_dashboardCoverageAndCliUseRealSessionsAndEnforceTenant() throws Exception {
        String id=session("2026-08-25","18:00","plan-ring");validate(id);audience(id,1,0);
        var from=Instant.parse("2026-08-23T22:00:00Z");var to=from.plusSeconds(7*86400);
        try(var tenant=TenantContext.open(CLUB)) {
            assertThat(occupancy.sessions(CLUB,from,to)).hasSize(1).first().satisfies(c -> {assertThat(c.booked()).isEqualTo(1);assertThat(c.capacity()).isEqualTo(5);});
            var rows=dashboardRisk.rows(CLUB,LocalDate.of(2026,8,24));assertThat(rows).hasSize(1);assertThat(rows.getFirst().description().resolve("en").value()).isEqualTo("D and up");assertThat(rows.getFirst().status()).isEqualTo("WILL_CANCEL");
            assertThatThrownBy(() -> occupancy.sessions(OTHER,from,to)).isInstanceOf(ApiException.class);
            assertThatThrownBy(() -> dashboardRisk.rows(OTHER,LocalDate.of(2026,8,24))).isInstanceOf(ApiException.class);
            assertThat(sessions.findActiveBetween(CLUB,from,to)).hasSize(1);assertThat(sessions.countFutureByRing("plan-ring",clock.instant())).isEqualTo(1);assertThat(sessions.countFutureByInstructor("plan-instructor",clock.instant())).isEqualTo(1);
        }
        var coverage=ok("GET","/coverage?weekId="+session(id).path("weekId").asText(),null);assertThat(coverage.path("levels").findValuesAsText("booked")).contains("1");
        modules(Module.COURSES);mongo.updateFirst(Query.query(Criteria.where("_id").is("plan-ring")),new Update().set("activeSetupId","setup-example"),"rings");
        assertThat(memberGrid("2026-08-25",false).at("/columns/0").hasNonNull("activeSetupId"))
                .as("A ring pointer without a mounted setup must not give members a broken link").isFalse();
        clock.setInstant(Instant.parse("2026-08-25T17:15:00Z"));
        finishCommand.run(new org.springframework.boot.DefaultApplicationArguments("--core.command=scheduling:finish-ended","--club="+CLUB));
        finishCommand.run(new org.springframework.boot.DefaultApplicationArguments("--core.command=scheduling:finish-ended"));
        assertThat(session(id).path("state").asText()).isEqualTo("FINISHED");
        assertThatThrownBy(() -> finishCommand.run(new org.springframework.boot.DefaultApplicationArguments("--club=missing"))).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> finishCommand.run(new org.springframework.boot.DefaultApplicationArguments("--club"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> finishCommand.run(new org.springframework.boot.DefaultApplicationArguments("unexpected"))).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void T_06_12_T_06_36_validationSeesTrainingAndActiveBlocksAndHonorsModuleRemoval() throws Exception {
        modules(Module.FREE_TRAINING,Module.ACTIVITIES);String id=session("2026-08-25","18:00","plan-ring");String week=session(id).path("weekId").asText();
        var from=Instant.parse("2026-08-25T16:00:00Z");doubles.training.add(new TrainingConflictPort.Booking("training","plan-ring",from,from.plusSeconds(1800),"Private","Dog"));
        error("POST","/weeks/"+week+"/validation",Map.of(),ErrorCode.WEEK_INCONSISTENT);assertThat(ok("GET","/weeks/"+week+"/calendar?filter=DRAFT",null).toString()).contains("RING_TRAINING_CONFLICT");
        modules();assertThat(ok("GET","/weeks/"+week+"/calendar?filter=DRAFT",null).toString()).doesNotContain("RING_TRAINING_CONFLICT");
        mongo.insert(new RingBlock("generated-conflict",CLUB,"plan-ring",from.minusSeconds(86400),from.plusSeconds(3600),RingBlockKind.BLOCK,RingBlockReason.ACTIVITY,null,"old-activity",RingBlockState.ACTIVE,null,null,0L,clock.instant(),"admin",clock.instant(),"admin"));
        assertThat(memberGrid("2026-08-25",false).toString()).doesNotContain("ACTIVITY");
        error("POST","/weeks/"+week+"/validation",Map.of(),ErrorCode.WEEK_INCONSISTENT);
        assertThat(ok("GET","/weeks/"+week+"/calendar?filter=DRAFT",null).toString()).contains("RING_BLOCKED");
        mongo.remove(Query.query(Criteria.where("_id").is("generated-conflict")),"ring_blocks");validate(id);
        var invalid=new LinkedHashMap<String,Object>();invalid.put("version",session(id).path("version").asLong());invalid.put("instructorIds",List.of("plan-instructor","plan-instructor-2"));
        error("PATCH","/class-sessions/"+id,invalid,ErrorCode.TOO_MANY_INSTRUCTORS);
    }
    /** E5-T20 step 6 (E4-W05 question 5, CONVENCIONS_API §5-§6): an unknown `view` names its field, like every other 400 VALIDATION_ERROR. */
    @Test void T_06_20_anUnknownDayGridViewIsAValidationErrorOnTheViewField() throws Exception {
        for(String role:List.of("MEMBER","ADMIN")) {
            var body=mapper.readTree(mvc.perform(call("GET","/day-grid?date=2026-08-25&view=foo",null)
                    .with(jwt().jwt(j -> j.subject("planning-member").claim("clubId",CLUB)).authorities(() -> "ROLE_"+role)))
                    .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsByteArray());
            assertThat(body.path("code").asText()).as(role).isEqualTo("VALIDATION_ERROR");
            assertThat(body.at("/details/field").asText()).as(role+" "+body).isEqualTo("view");
            assertThat(body.at("/details/fieldErrors")).as(role+" "+body).hasSize(1);
            assertThat(body.at("/details/fieldErrors/0/field").asText()).isEqualTo("view");
            assertThat(body.at("/details/fieldErrors/0/code").asText()).isEqualTo("INVALID_VALUE");
        }
        assertThat(memberGrid("2026-08-25",false).path("date").asText()).isEqualTo("2026-08-25");
    }
    void fieldError(String method,String path,Object body,String field,String code) throws Exception {
        mvc.perform(call(method,path,body)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details.fieldErrors[0].field").value(field)).andExpect(jsonPath("$.details.fieldErrors[0].code").value(code));
    }
    String riskText(String date) throws Exception { return memberGrid(date,false).at("/rows/0/cells/0/riskText").asText(); }
    /** R-06-13 and S15 §6 (E37), INC-40 (E11-T10): the tooltip writes «7:30» and promises the cancellation only when P2 will act on the class. */
    @Test void T_06_06_INC_40_theRiskTooltipPromisesTheCancellationOnlyWhenTheReviewWillAct() throws Exception {
        String id=session("2026-08-25","18:00","plan-ring");validate(id);counts(id,1,0);
        assertThat(riskText("2026-08-25")).contains("abans de les 7:30 de dimarts","s'anul·larà").doesNotContain("07:30");
        parameter("jobs.riskReview.enabled",false,"bool");
        assertThat(riskText("2026-08-25")).as("the risk-review job is off").contains("7:30","el club decidirà").doesNotContain("s'anul·larà");
        parameter("jobs.riskReview.enabled",true,"bool");parameter("classes.riskReviewTime","19:00","time");
        assertThat(memberGrid("2026-08-25",false).at("/rows/0/cells/0/atRisk").asBoolean()).isTrue();
        assertThat(riskText("2026-08-25")).as("the class starts before its review").contains("19:00","el club decidirà").doesNotContain("s'anul·larà");
    }
    /**
     * S06 §3 / R-06-02, S05 R-05-03 and R-06-05, INC-40 (E11-T10): an empty or repeated `instructorIds` is a 400 VALIDATION_ERROR
     * on the field (only more than the maximum is TOO_MANY_INSTRUCTORS); a newly chosen level or instructor must be active,
     * while a class that already has an inactive one keeps it and stays editable.
     */
    @Test void T_06_13_INC_40_instructorListsAndInactiveReferencesOfClassSessions() throws Exception {
        var body=new LinkedHashMap<String,Object>(Map.of("date","2026-08-25","startTime","18:00","endTime","19:00","ringId","plan-ring","instructorIds",List.of(),"levelIds",List.of("plan-level-D")));
        // The POST's Bean Validation already answers an empty list (NotEmpty); the PATCH below answers it with the same field code.
        fieldError("POST","/class-sessions",body,"instructorIds","NotEmpty");
        parameter("classes.maxInstructorsPerClass",2,"int");
        body.put("instructorIds",List.of("plan-instructor","plan-instructor"));fieldError("POST","/class-sessions",body,"instructorIds","INVALID_VALUE");
        body.put("instructorIds",List.of("plan-instructor","plan-instructor-2","plan-instructor-3"));error("POST","/class-sessions",body,ErrorCode.TOO_MANY_INSTRUCTORS);
        body.put("instructorIds",List.of("plan-instructor-2"));body.put("levelIds",List.of("plan-level-F"));String kept=ok("POST","/class-sessions",body).path("id").asText();
        body.put("startTime","20:00");body.put("endTime","21:00");body.put("instructorIds",List.of("plan-instructor"));body.put("levelIds",List.of("plan-level-G"));
        String other=ok("POST","/class-sessions",body).path("id").asText();
        mongo.updateFirst(Query.query(Criteria.where("_id").is("plan-level-F")),new Update().set("active",false),"levels");
        mongo.updateFirst(Query.query(Criteria.where("_id").is("plan-instructor-2")),new Update().set("active",false),"instructors");
        body.put("startTime","09:00");body.put("endTime","10:00");body.put("levelIds",List.of("plan-level-F"));fieldError("POST","/class-sessions",body,"levelIds","INVALID_VALUE");
        var edited=patch(kept,Map.of("capacity",3));
        assertThat(edited.path("levelIds")).extracting(JsonNode::asText).containsExactly("plan-level-F");assertThat(edited.path("instructorIds")).extracting(JsonNode::asText).containsExactly("plan-instructor-2");
        patch(kept,Map.of("levelIds",List.of("plan-level-F","plan-level-G")));
        fieldError("PATCH","/class-sessions/"+other,Map.of("version",session(other).path("version").asLong(),"levelIds",List.of("plan-level-G","plan-level-F")),"levelIds","INVALID_VALUE");
        fieldError("PATCH","/class-sessions/"+other,Map.of("version",session(other).path("version").asLong(),"instructorIds",List.of("plan-instructor-2")),"instructorIds","INVALID_VALUE");
        fieldError("PATCH","/class-sessions/"+other,Map.of("version",session(other).path("version").asLong(),"instructorIds",List.of()),"instructorIds","NotEmpty");
        fieldError("PATCH","/class-sessions/"+other,Map.of("version",session(other).path("version").asLong(),"instructorIds",List.of("plan-instructor","plan-instructor")),"instructorIds","INVALID_VALUE");
    }
    /** R-06-10 and T-06-15, INC-40 (E11-T10): a booking whose member is erased (R-14-15) or whose dog is gone is a neutral row, never a 404. */
    @Test void T_06_15_INC_40_thePreviewShowsAnErasedMemberAndAMissingDogAsNeutralRows() throws Exception {
        modules(Module.SMS);String id=session("2026-08-25","18:00","plan-ring");validate(id);audience(id,3,0);
        mongo.updateFirst(Query.query(Criteria.where("_id").is("student-1")),new Update().set("erasedAt",new Date()).set("firstName","Abonat suprimit").set("lastName1","#87")
                .set("contactEmails",List.of()).set("phones",List.of()).set("accountId",null),"members");
        mongo.remove(Query.query(Criteria.where("_id").is("dog-2")),"dogs");
        var preview=ok("GET","/class-sessions/"+id+"/cancellation-preview",null);
        assertThat(preview.path("bookings")).hasSize(3);assertThat(preview.path("waitlistCount").asInt()).isZero();
        var erased=preview.at("/bookings/1");
        assertThat(erased.path("bookingId").asText()).isEqualTo("booking-1");assertThat(erased.path("memberName").asText()).isEqualTo("Abonat suprimit");
        assertThat(erased.path("dogName").asText()).isEqualTo("Dog1");assertThat(erased.path("channels")).isEmpty();assertThat(erased.path("phoneCount").asInt()).isZero();
        var dogless=preview.at("/bookings/2");
        assertThat(dogless.path("memberName").asText()).isEqualTo("Student2 Example");assertThat(dogless.path("dogName").asText()).isEmpty();assertThat(dogless.path("levelName").isNull() || dogless.path("levelName").isMissingNode()).isTrue();
        assertThat(dogless.path("channels").toString()).isEqualTo("[\"APP\",\"EMAIL\",\"SMS\"]");
    }
    /** R-06-09 and S06 §8 (N-08b), INC-40 (E11-T10): a change of instructors is a change of the set; a reorder notifies nobody and keeps the order sent. */
    @Test void T_06_13_INC_40_reorderingTheInstructorsSendsNoN08b() throws Exception {
        parameter("classes.maxInstructorsPerClass",2,"int");
        var body=new LinkedHashMap<String,Object>(Map.of("date","2026-08-25","startTime","18:00","endTime","19:00","ringId","plan-ring","instructorIds",List.of("plan-instructor","plan-instructor-2"),"levelIds",List.of("plan-level-D")));
        String id=ok("POST","/class-sessions",body).path("id").asText();validate(id);audience(id,3,0);
        patch(id,Map.of("instructorIds",List.of("plan-instructor-2","plan-instructor")));dispatcher.dispatch();
        assertThat(notifications("N-08b")).isEmpty();
        assertThat(session(id).path("instructorIds")).extracting(JsonNode::asText).containsExactly("plan-instructor-2","plan-instructor");
        var updated=mongo.find(Query.query(Criteria.where("clubId").is(CLUB).and("type").is("ClassSessionUpdated")),Document.class,"domain_events");
        assertThat(updated).hasSize(1);assertThat(updated.getFirst().get("payload",Document.class).get("diff",Document.class)).doesNotContainKey("instructorIds");
        // E11-T17 (N3 of E11-T10's review): a pure reorder changes nothing, so the class with bookings gets no audit entry either.
        var edits=Query.query(Criteria.where("clubId").is(CLUB).and("action").is("CLASS_UPDATED_WITH_BOOKINGS").and("entityId").is(id));
        assertThat(mongo.count(edits,"audit_entries")).as("no CLASS_UPDATED_WITH_BOOKINGS for a reorder").isZero();
        patch(id,Map.of("instructorIds",List.of("plan-instructor")));dispatcher.dispatch();
        assertThat(notifications("N-08b")).isNotEmpty();
        assertThat(mongo.count(edits,"audit_entries")).as("a real change of the instructors is audited").isEqualTo(1);
    }
    @TestConfiguration(proxyBeanMethods=false) static class Ports {
        @Bean @org.springframework.context.annotation.Primary Doubles schedulingTestPorts(EventPublisher events,ClubConfigService configs,java.time.Clock clock) { return new Doubles(events,configs,clock); }
    }
    static class Doubles implements ClassBookingsPort,TrainingConflictPort,TrainingOccupancyPort,ActivityTitlePort {
        final Map<String,List<BookingRef>> bookings=new HashMap<>();final Map<String,List<WaitlistRef>> waiting=new HashMap<>();final Map<String,Set<String>> holds=new HashMap<>();final Set<String> cancelled=new HashSet<>();final List<TrainingConflictPort.Booking> training=new ArrayList<>();boolean fail;
        private final EventPublisher events;private final ClubConfigService configs;private final java.time.Clock clock;
        Doubles(EventPublisher events,ClubConfigService configs,java.time.Clock clock) {this.events=events;this.configs=configs;this.clock=clock;}
        void clear() {bookings.clear();waiting.clear();holds.clear();cancelled.clear();training.clear();fail=false;gateAt=null;gateRelease.countDown();}
        /** E5-T28: the next {@link #lockSlots} of a slot starting at {@code at} waits, inside its transaction, until {@link #release()}. */
        volatile Instant gateAt; volatile CountDownLatch gateEntered=new CountDownLatch(0),gateRelease=new CountDownLatch(0);
        void hold(Instant at) {gateEntered=new CountDownLatch(1);gateRelease=new CountDownLatch(1);gateAt=at;}
        void awaitHeld() throws InterruptedException {assertThat(gateEntered.await(30,TimeUnit.SECONDS)).as("the held transaction reached lockSlots").isTrue();}
        void release() {gateRelease.countDown();}
        public List<BookingRef> activeBookings(String id) {return cancelled.contains(id)?List.of():List.copyOf(bookings.getOrDefault(id,List.of()));}
        public List<WaitlistRef> liveWaitlist(String id) {return cancelled.contains(id)?List.of():List.copyOf(waiting.getOrDefault(id,List.of()));}
        public List<WaitlistRef> waitlistEntries(List<String> ids) {return waiting.values().stream().flatMap(List::stream).filter(w -> ids.contains(w.entryId())).toList();}
        public List<BookingRef> clubCancelled(String id) {return cancelled.contains(id)?List.copyOf(bookings.getOrDefault(id,List.of())):List.of();}
        public List<BookingRef> bookings(List<String> ids) {return bookings.values().stream().flatMap(List::stream).filter(b -> ids.contains(b.bookingId())).toList();}
        public CancellationEffects cancelAllByClub(String id,String reason,String actor) {
            var result=new CancellationEffects(activeBookings(id),liveWaitlist(id));boolean was=cancelled.contains(id);cancelled.add(id);
            var removedHolds=holds.remove(id);
            undo(() -> {if(!was) cancelled.remove(id);if(removedHolds!=null) holds.put(id,removedHolds);});
            if(configs.get(TenantContext.require()).modules().contains(Module.PACKS)) for(var booking:result.bookings()) if(booking.paidWithPack()) events.publish(new Refund(TenantContext.require(),booking.bookingId(),clock.instant(),Map.of("bookingId",booking.bookingId()),actor));
            if(fail) throw new IllegalStateException("Forced booking failure");return result;
        }
        public List<TrainingConflictPort.Booking> findActiveBookings(String ring,Instant from,Instant to) {return training.stream().filter(b -> b.ringId().equals(ring) && b.from().isBefore(to) && from.isBefore(b.to())).toList();}
        public void cancelByClub(List<String> ids,String reason) {var removed=training.stream().filter(b -> ids.contains(b.bookingId())).toList();training.removeAll(removed);undo(() -> training.addAll(removed));if(fail) throw new IllegalStateException("Forced training failure");}
        public void lockSlots(String ring,Instant from,Instant to) {
            if(!from.equals(gateAt)) return;
            gateAt=null;gateEntered.countDown();
            try {gateRelease.await(30,TimeUnit.SECONDS);} catch(InterruptedException interrupted) {Thread.currentThread().interrupt();}
        }
        public List<Interval> occupancy(Instant from,Instant to,Collection<String> rings,String role) {return training.stream().filter(b -> b.from().isBefore(to) && from.isBefore(b.to())).map(b -> new Interval(b.ringId(),b.from(),b.to(),Type.TRAINING,"TRAINING",b.memberName(),b.dogName(),null,b.bookingId(),"dog-"+b.bookingId())).toList();}
        public Map<String,String> titles(Collection<String> ids,Locale locale) {var titles=new HashMap<String,String>();ids.forEach(id -> titles.put(id,"Example activity"));return titles;}
        private void undo(Runnable action) {assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {public void afterCompletion(int status) {if(status!=STATUS_COMMITTED) action.run();}});}
    }
    record Refund(String clubId,String aggregateId,Instant occurredAt,Map<String,Object> payload,String actorAccountId) implements DomainEvent {
        public String type(){return "PackRefunded";}public String aggregateType(){return "Pack";}public String impersonatedMemberId(){return null;}public Origin origin(){return Origin.BACKOFFICE;}
    }
    @Test void Word_dayGridKeepsDraftFilterAndMembersCannotRequestDrafts() throws Exception {
        var id = session("2026-08-25", "16:00", "plan-ring");
        assertThat(ok("GET", "/day-grid?date=2026-08-25&view=instructor&state=DRAFT", null).toString()).contains(id, "DRAFT");
        assertThat(ok("GET", "/day-grid?date=2026-08-25&view=instructor&state=ACTIVE", null).toString()).doesNotContain(id);
        mvc.perform(call("GET", "/day-grid?date=2026-08-25&view=member&state=DRAFT", null)
                .with(jwt().jwt(j -> j.subject("planning-member").claim("clubId", CLUB)).authorities(() -> "ROLE_MEMBER"))).andExpect(status().isForbidden());
    }

}
