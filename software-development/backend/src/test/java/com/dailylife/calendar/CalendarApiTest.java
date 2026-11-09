package com.dailylife.calendar;

import static org.assertj.core.api.Assertions.assertThat;

import com.dailylife.support.IntegrationTest;
import com.dailylife.support.UserSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/** US-CAL-01..04 (TC-015..TC-018, TC-R01..R05). 1 Feb 2027 is a Monday. */
class CalendarApiTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    UserSession me;

    @BeforeEach
    void setUp() throws Exception {
        me = UserSession.create(mvc, json);
    }

    private static Map<String, Object> event(String title, String start, String end, Object... kv) {
        Map<String, Object> m = new HashMap<>();
        m.put("title", title);
        m.put("startAt", start);
        m.put("endAt", end);
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private JsonNode create(Map<String, Object> body) throws Exception {
        MockHttpServletResponse res = me.post("/api/v1/events", body);
        assertThat(res.getStatus()).as(res.getContentAsString()).isEqualTo(201);
        return me.read(res);
    }

    private JsonNode list(String from, String to) throws Exception {
        MockHttpServletResponse res = me.get("/api/v1/events?from=" + from + "&to=" + to);
        assertThat(res.getStatus()).as(res.getContentAsString()).isEqualTo(200);
        return me.read(res);
    }

    @Test
    @DisplayName("US-CAL-01 a 09:00 Johannesburg event is stored as 07:00 UTC and listed in its window")
    void createAndList() throws Exception {
        JsonNode e = create(event("Study session", "2027-02-01T09:00:00+02:00", "2027-02-01T11:00:00+02:00",
                "location", "Library"));
        assertThat(e.get("startAt").asText()).isEqualTo("2027-02-01T07:00:00Z");
        assertThat(e.get("timezone").asText()).isEqualTo("Africa/Johannesburg");
        assertThat(e.get("conflicts")).isEmpty();
        assertThat(list("2027-02-01", "2027-02-02")).hasSize(1);
        assertThat(list("2027-02-02", "2027-02-03")).isEmpty();
    }

    @Test
    @DisplayName("TC-015 an end before the start is rejected with 422 on endAt")
    void endBeforeStart() throws Exception {
        MockHttpServletResponse res = me.post("/api/v1/events",
                event("Bad", "2027-02-01T10:00:00+02:00", "2027-02-01T09:00:00+02:00"));
        assertThat(res.getStatus()).isEqualTo(422);
        assertThat(me.read(res).get("details").get(0).get("field").asText()).isEqualTo("endAt");
    }

    @Test
    @DisplayName("A weekly series is expanded into occurrences inside the window")
    void weeklyExpansion() throws Exception {
        create(event("Lecture", "2027-02-01T09:00:00+02:00", "2027-02-01T10:00:00+02:00", "rrule", "FREQ=WEEKLY"));
        JsonNode occ = list("2027-02-01", "2027-02-22");
        assertThat(occ).hasSize(3);
        assertThat(occ.get(1).get("occurrenceStart").asText()).isEqualTo("2027-02-08T07:00:00Z");
        assertThat(occ.get(1).get("recurring").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("TC-016 a weekly 09:00 London event stays at 09:00 local across the DST change")
    void dstInUserTimezone() throws Exception {
        me.patch("/api/v1/users/me/settings", Map.of("timezone", "Europe/London"));
        create(event("Standup", "2027-03-15T09:00:00Z", "2027-03-15T09:15:00Z", "rrule", "FREQ=WEEKLY"));
        JsonNode occ = list("2027-03-15", "2027-04-12");
        assertThat(occ).hasSize(4);
        for (JsonNode o : occ) {
            LocalTime local = Instant.parse(o.get("startAt").asText()).atZone(ZoneId.of("Europe/London")).toLocalTime();
            assertThat(local).isEqualTo(LocalTime.of(9, 0));
        }
    }

    @Test
    @DisplayName("TC-017 editing one occurrence changes only that date")
    void editOneOccurrence() throws Exception {
        String id = create(event("Gym", "2027-02-01T18:00:00+02:00", "2027-02-01T19:00:00+02:00",
                "rrule", "FREQ=WEEKLY")).get("id").asText();
        MockHttpServletResponse res = me.patch("/api/v1/events/" + id + "?scope=this&occurrence=2027-02-08T16:00:00Z",
                Map.of("title", "Gym with Sipho", "startAt", "2027-02-08T19:00:00+02:00",
                        "endAt", "2027-02-08T20:00:00+02:00"));
        assertThat(res.getStatus()).as(res.getContentAsString()).isEqualTo(200);

        JsonNode occ = list("2027-02-01", "2027-02-22");
        assertThat(occ).hasSize(3);
        assertThat(occ.get(0).get("title").asText()).isEqualTo("Gym");
        assertThat(occ.get(1).get("title").asText()).isEqualTo("Gym with Sipho");
        assertThat(occ.get(1).get("startAt").asText()).isEqualTo("2027-02-08T17:00:00Z");
        assertThat(occ.get(2).get("title").asText()).isEqualTo("Gym");
    }

    @Test
    @DisplayName("TC-R02 editing the whole series changes every occurrence")
    void editWholeSeries() throws Exception {
        String id = create(event("Choir", "2027-02-02T18:00:00+02:00", "2027-02-02T19:00:00+02:00",
                "rrule", "FREQ=WEEKLY")).get("id").asText();
        me.patch("/api/v1/events/" + id, Map.of("title", "Choir practice"));
        for (JsonNode o : list("2027-02-01", "2027-02-22")) {
            assertThat(o.get("title").asText()).isEqualTo("Choir practice");
        }
    }

    @Test
    @DisplayName("TC-R04 deleting one occurrence removes only that date; a wrong occurrence is 404")
    void deleteOneOccurrence() throws Exception {
        String id = create(event("Tutoring", "2027-02-03T15:00:00+02:00", "2027-02-03T16:00:00+02:00",
                "rrule", "FREQ=WEEKLY")).get("id").asText();
        assertThat(me.delete("/api/v1/events/" + id + "?scope=this&occurrence=2027-02-10T13:00:00Z").getStatus())
                .isEqualTo(204);
        JsonNode occ = list("2027-02-01", "2027-02-22");
        assertThat(occ).hasSize(2);
        assertThat(occ.get(1).get("occurrenceStart").asText()).isEqualTo("2027-02-17T13:00:00Z");

        assertThat(me.delete("/api/v1/events/" + id + "?scope=this&occurrence=2027-02-11T13:00:00Z").getStatus())
                .isEqualTo(404);
    }

    @Test
    @DisplayName("Removing the repeat rule turns the series back into a single event")
    void clearRrule() throws Exception {
        String id = create(event("Swim", "2027-02-01T07:00:00+02:00", "2027-02-01T08:00:00+02:00",
                "rrule", "FREQ=DAILY")).get("id").asText();
        me.patch("/api/v1/events/" + id, Map.of("clearRrule", true));
        assertThat(list("2027-02-01", "2027-02-08")).hasSize(1);
    }

    @Test
    @DisplayName("TC-018 an overlapping event is saved and the response lists the clash")
    void conflictWarning() throws Exception {
        String a = create(event("Meeting", "2027-02-04T10:00:00+02:00", "2027-02-04T11:00:00+02:00"))
                .get("id").asText();
        JsonNode b = create(event("Dentist", "2027-02-04T10:30:00+02:00", "2027-02-04T11:30:00+02:00"));
        assertThat(b.get("conflicts")).hasSize(1);
        assertThat(b.get("conflicts").get(0).get("id").asText()).isEqualTo(a);
        JsonNode c = create(event("Lunch", "2027-02-04T11:00:00+02:00", "2027-02-04T12:00:00+02:00"));
        assertThat(c.get("conflicts")).hasSize(1);   // touches Meeting's end exactly: only Dentist overlaps
    }

    @Test
    @DisplayName("BR-08 all-day events run from midnight to midnight in the user's timezone")
    void allDay() throws Exception {
        JsonNode e = create(event("Public holiday", "2027-02-03T00:00:00+02:00", "2027-02-03T00:00:00+02:00",
                "allDay", true));
        assertThat(e.get("startAt").asText()).isEqualTo("2027-02-02T22:00:00Z");
        assertThat(e.get("endAt").asText()).isEqualTo("2027-02-03T22:00:00Z");
        assertThat(e.get("allDay").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("FR-CAL-06 tasks link to events and are visible from both sides; other users' tasks cannot be linked")
    void linkTasks() throws Exception {
        String eventId = create(event("Exam", "2027-02-05T09:00:00+02:00", "2027-02-05T12:00:00+02:00"))
                .get("id").asText();
        String taskId = me.read(me.post("/api/v1/tasks", Map.of("title", "Revise chapter 7"))).get("id").asText();

        assertThat(mvcPut("/api/v1/events/" + eventId + "/tasks/" + taskId).getStatus()).isEqualTo(204);
        assertThat(me.read(me.get("/api/v1/events/" + eventId)).get("linkedTaskIds").get(0).asText()).isEqualTo(taskId);
        assertThat(me.read(me.get("/api/v1/tasks/" + taskId + "/events")).get(0).get("id").asText()).isEqualTo(eventId);
        assertThat(me.read(me.get("/api/v1/events/" + eventId + "/tasks")).get(0).get("title").asText())
                .isEqualTo("Revise chapter 7");

        UserSession other = UserSession.create(mvc, json);
        String foreignTask = other.read(other.post("/api/v1/tasks", Map.of("title", "Not yours"))).get("id").asText();
        assertThat(mvcPut("/api/v1/events/" + eventId + "/tasks/" + foreignTask).getStatus()).isEqualTo(404);

        assertThat(me.delete("/api/v1/events/" + eventId + "/tasks/" + taskId).getStatus()).isEqualTo(204);
        assertThat(me.read(me.get("/api/v1/events/" + eventId)).get("linkedTaskIds")).isEmpty();
    }

    @Test
    @DisplayName("TC-SEC-01 another user's event returns 404 and never appears in their calendar")
    void otherUsersEvent() throws Exception {
        String id = create(event("Private", "2027-02-06T09:00:00+02:00", "2027-02-06T10:00:00+02:00"))
                .get("id").asText();
        UserSession other = UserSession.create(mvc, json);
        assertThat(other.get("/api/v1/events/" + id).getStatus()).isEqualTo(404);
        assertThat(other.patch("/api/v1/events/" + id, Map.of("title", "x")).getStatus()).isEqualTo(404);
        assertThat(other.delete("/api/v1/events/" + id).getStatus()).isEqualTo(404);
        assertThat(other.read(other.get("/api/v1/events?from=2027-02-06&to=2027-02-07"))).isEmpty();
    }

    private MockHttpServletResponse mvcPut(String path) throws Exception {
        return me.put(path);
    }
}
