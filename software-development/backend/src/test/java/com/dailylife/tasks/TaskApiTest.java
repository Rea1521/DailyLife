package com.dailylife.tasks;

import static org.assertj.core.api.Assertions.assertThat;

import com.dailylife.support.IntegrationTest;
import com.dailylife.support.UserSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/** US-TASK-01..04 and SADS 8.1/8.3 business rules (TC-009..TC-014, TC-R12..R14, TC-SEC-01/02). */
class TaskApiTest extends IntegrationTest {

    private static final ZoneId JHB = ZoneId.of("Africa/Johannesburg");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    UserSession me;

    @BeforeEach
    void setUp() throws Exception {
        me = UserSession.create(mvc, json);
    }

    private JsonNode createTask(Map<String, Object> body) throws Exception {
        MockHttpServletResponse res = me.post("/api/v1/tasks", body);
        assertThat(res.getStatus()).as(res.getContentAsString()).isEqualTo(201);
        return me.read(res);
    }

    private static Map<String, Object> task(String title, Object... kv) {
        Map<String, Object> m = new HashMap<>();
        m.put("title", title);
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private static String at(LocalDate date, int hour) {
        return ZonedDateTime.of(date, LocalTime.of(hour, 0), JHB).toOffsetDateTime().toString();
    }

    private static LocalDate today() {
        return LocalDate.now(JHB);
    }

    @Test
    @DisplayName("TC-009 a task with only a title gets MEDIUM priority, TODO status and belongs to the caller")
    void createDefaults() throws Exception {
        JsonNode t = createTask(task("Complete project specification"));
        assertThat(t.get("priority").asText()).isEqualTo("MEDIUM");
        assertThat(t.get("status").asText()).isEqualTo("TODO");
        assertThat(me.get("/api/v1/tasks/" + t.get("id").asText()).getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("TC-010 an empty title is rejected with 422 on the title field")
    void emptyTitle() throws Exception {
        MockHttpServletResponse res = me.post("/api/v1/tasks", task("   "));
        assertThat(res.getStatus()).isEqualTo(422);
        assertThat(me.read(res).get("details").get(0).get("field").asText()).isEqualTo("title");
    }

    @Test
    @DisplayName("TC-011 completing a task sets COMPLETED and completedAt; reopening clears them")
    void completeAndReopen() throws Exception {
        String id = createTask(task("Finish assignment", "dueAt", at(today(), 12))).get("id").asText();
        JsonNode done = me.read(me.post("/api/v1/tasks/" + id + "/complete", null)).get("task");
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(done.get("completedAt").isNull()).isFalse();

        JsonNode reopened = me.read(me.post("/api/v1/tasks/" + id + "/reopen", null));
        assertThat(reopened.get("status").asText()).isEqualTo("TODO");
        assertThat(reopened.has("completedAt")).isFalse();
    }

    @Test
    @DisplayName("TC-012 completing Monday of a Mon/Wed task creates Wednesday with the same content and subtasks")
    void weeklyRecurringRollsForward() throws Exception {
        LocalDate monday = today().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        JsonNode t = createTask(task("Gym", "priority", "HIGH", "dueAt", at(monday, 6),
                "rrule", "FREQ=WEEKLY;BYDAY=MO,WE"));
        String id = t.get("id").asText();
        me.post("/api/v1/tasks/" + id + "/subtasks", task("Pack bag"));

        JsonNode result = me.read(me.post("/api/v1/tasks/" + id + "/complete", null));
        JsonNode next = result.get("nextOccurrence");
        Instant expected = ZonedDateTime.of(monday.plusDays(2), LocalTime.of(6, 0), JHB).toInstant();
        assertThat(Instant.parse(next.get("dueAt").asText())).isEqualTo(expected);
        assertThat(next.get("title").asText()).isEqualTo("Gym");
        assertThat(next.get("priority").asText()).isEqualTo("HIGH");
        assertThat(next.get("seriesId").asText()).isEqualTo(t.get("seriesId").asText());
        assertThat(next.get("subtasks")).hasSize(1);
        assertThat(next.get("subtasks").get(0).get("status").asText()).isEqualTo("TODO");
    }

    @Test
    @DisplayName("TC-R12 a daily task completed 3 days late creates exactly one next occurrence, after now")
    void lateCompletion() throws Exception {
        String id = createTask(task("Read", "dueAt", at(today().minusDays(3), 6), "rrule", "FREQ=DAILY"))
                .get("id").asText();
        Instant before = Instant.now();
        JsonNode next = me.read(me.post("/api/v1/tasks/" + id + "/complete", null)).get("nextOccurrence");
        Instant due = Instant.parse(next.get("dueAt").asText());
        assertThat(due).isAfter(before).isBefore(before.plus(Duration.ofDays(1)).plusSeconds(60));
        assertThat(due.atZone(JHB).toLocalTime()).isEqualTo(LocalTime.of(6, 0));
    }

    @Test
    @DisplayName("TC-R13 an overdue daily task stays a single open occurrence")
    void overdueStaysSingle() throws Exception {
        JsonNode t = createTask(task("Journal", "dueAt", at(today().minusDays(3), 6), "rrule", "FREQ=DAILY"));
        JsonNode page = me.read(me.get("/api/v1/tasks?overdue=true"));
        long inSeries = 0;
        for (JsonNode item : page.get("items")) {
            if (t.get("seriesId").asText().equals(item.path("seriesId").asText())) inSeries++;
        }
        assertThat(inSeries).isEqualTo(1);
        assertThat(page.get("items").get(0).get("overdue").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("TC-R14 skipping marks the occurrence skipped and creates the next one")
    void skip() throws Exception {
        String id = createTask(task("Water plants", "dueAt", at(today().plusDays(1), 8), "rrule", "FREQ=DAILY"))
                .get("id").asText();
        JsonNode res = me.read(me.post("/api/v1/tasks/" + id + "/skip", null));
        assertThat(res.get("task").get("status").asText()).isEqualTo("CANCELLED");
        assertThat(res.get("task").get("skipped").asBoolean()).isTrue();
        assertThat(res.get("nextOccurrence").get("status").asText()).isEqualTo("TODO");
    }

    @Test
    @DisplayName("TC-R11 COUNT=1: completing the only occurrence ends the series")
    void countEndsSeries() throws Exception {
        String id = createTask(task("One-off", "dueAt", at(today().plusDays(1), 8), "rrule", "FREQ=DAILY;COUNT=1"))
                .get("id").asText();
        JsonNode res = me.read(me.post("/api/v1/tasks/" + id + "/complete", null));
        assertThat(res.has("nextOccurrence")).isFalse();
    }

    @Test
    @DisplayName("Deleting a series removes the open occurrence")
    void deleteSeries() throws Exception {
        String id = createTask(task("Stretch", "dueAt", at(today().plusDays(1), 7), "rrule", "FREQ=DAILY"))
                .get("id").asText();
        assertThat(me.delete("/api/v1/tasks/" + id + "?scope=series").getStatus()).isEqualTo(204);
        assertThat(me.get("/api/v1/tasks/" + id).getStatus()).isEqualTo(404);
    }

    @Test
    @DisplayName("Invalid repeat rules and repeating tasks without a due date are rejected")
    void invalidRecurrence() throws Exception {
        MockHttpServletResponse bad = me.post("/api/v1/tasks", task("X", "dueAt", at(today(), 9), "rrule", "FREQ=HOURLY"));
        assertThat(bad.getStatus()).isEqualTo(422);
        assertThat(me.read(bad).get("details").get(0).get("field").asText()).isEqualTo("rrule");

        MockHttpServletResponse noDue = me.post("/api/v1/tasks", task("X", "rrule", "FREQ=DAILY"));
        assertThat(noDue.getStatus()).isEqualTo(422);
        assertThat(me.read(noDue).get("details").get(0).get("field").asText()).isEqualTo("dueAt");
    }

    @Test
    @DisplayName("TC-013 subtasks are one level deep and cannot repeat")
    void subtaskRules() throws Exception {
        String parent = createTask(task("Move flat")).get("id").asText();
        MockHttpServletResponse sub = me.post("/api/v1/tasks/" + parent + "/subtasks", task("Pack kitchen"));
        assertThat(sub.getStatus()).isEqualTo(201);
        String subId = me.read(sub).get("id").asText();

        assertThat(me.post("/api/v1/tasks/" + subId + "/subtasks", task("Too deep")).getStatus()).isEqualTo(422);
        assertThat(me.post("/api/v1/tasks/" + parent + "/subtasks",
                task("Repeat", "dueAt", at(today(), 9), "rrule", "FREQ=DAILY")).getStatus()).isEqualTo(422);

        JsonNode withSubs = me.read(me.get("/api/v1/tasks/" + parent));
        assertThat(withSubs.get("subtasks")).hasSize(1);
    }

    @Test
    @DisplayName("BR-03 a parent with a subtask in progress needs force=true to complete")
    void parentWithSubtaskInProgress() throws Exception {
        String parent = createTask(task("Assignment")).get("id").asText();
        me.post("/api/v1/tasks/" + parent + "/subtasks", task("Research", "status", "IN_PROGRESS"));
        assertThat(me.post("/api/v1/tasks/" + parent + "/complete", null).getStatus()).isEqualTo(409);
        assertThat(me.post("/api/v1/tasks/" + parent + "/complete?force=true", null).getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("TC-014 filters combine: status + priority + category")
    void filters() throws Exception {
        String cat = me.read(me.post("/api/v1/task-categories", Map.of("name", "Study"))).get("id").asText();
        createTask(task("A", "priority", "HIGH", "categoryId", cat));
        String done = createTask(task("B", "priority", "HIGH", "categoryId", cat)).get("id").asText();
        me.post("/api/v1/tasks/" + done + "/complete", null);
        createTask(task("C", "priority", "LOW", "categoryId", cat));
        createTask(task("D", "priority", "HIGH"));

        JsonNode page = me.read(me.get("/api/v1/tasks?status=TODO&priority=HIGH&categoryId=" + cat));
        assertThat(page.get("totalItems").asInt()).isEqualTo(1);
        assertThat(page.get("items").get(0).get("title").asText()).isEqualTo("A");
    }

    @Test
    @DisplayName("FR-TASK-12 sorting by priority puts HIGH first")
    void sortByPriority() throws Exception {
        createTask(task("low", "priority", "LOW"));
        createTask(task("high", "priority", "HIGH"));
        createTask(task("medium"));
        JsonNode items = me.read(me.get("/api/v1/tasks?sort=priority,desc")).get("items");
        assertThat(items.get(0).get("title").asText()).isEqualTo("high");
        assertThat(items.get(2).get("title").asText()).isEqualTo("low");
    }

    @Test
    @DisplayName("FR-TASK-10 full-text search matches words in the title or description")
    void search() throws Exception {
        createTask(task("Buy washing powder", "description", "From the corner shop"));
        createTask(task("Call the landlord"));
        assertThat(me.read(me.get("/api/v1/tasks?q=washing")).get("totalItems").asInt()).isEqualTo(1);
        assertThat(me.read(me.get("/api/v1/tasks?q=corner")).get("totalItems").asInt()).isEqualTo(1);
        assertThat(me.read(me.get("/api/v1/tasks?q=nothing-matches")).get("totalItems").asInt()).isZero();
    }

    @Test
    @DisplayName("BR-14 deleting a category keeps its tasks, uncategorised; names are unique per user")
    void categories() throws Exception {
        String cat = me.read(me.post("/api/v1/task-categories", Map.of("name", "Home", "color", "#16A34A")))
                .get("id").asText();
        assertThat(me.post("/api/v1/task-categories", Map.of("name", "home")).getStatus()).isEqualTo(409);
        String id = createTask(task("Clean", "categoryId", cat)).get("id").asText();

        assertThat(me.delete("/api/v1/task-categories/" + cat).getStatus()).isEqualTo(204);
        JsonNode t = me.read(me.get("/api/v1/tasks/" + id));
        assertThat(t.has("categoryId")).isFalse();
    }

    @Test
    @DisplayName("TC-SEC-01 another user's task returns 404 for read, update, complete and delete")
    void otherUsersTaskIsInvisible() throws Exception {
        String id = createTask(task("Private")).get("id").asText();
        UserSession other = UserSession.create(mvc, json);
        assertThat(other.get("/api/v1/tasks/" + id).getStatus()).isEqualTo(404);
        assertThat(other.patch("/api/v1/tasks/" + id, Map.of("title", "hacked")).getStatus()).isEqualTo(404);
        assertThat(other.post("/api/v1/tasks/" + id + "/complete", null).getStatus()).isEqualTo(404);
        assertThat(other.delete("/api/v1/tasks/" + id).getStatus()).isEqualTo(404);
        assertThat(other.post("/api/v1/tasks/" + id + "/subtasks", task("x")).getStatus()).isEqualTo(422);
        assertThat(me.read(me.get("/api/v1/tasks/" + id)).get("title").asText()).isEqualTo("Private");
        assertThat(other.read(other.get("/api/v1/tasks")).get("totalItems").asInt()).isZero();
    }

    @Test
    @DisplayName("TC-SEC-02 a userId in the request body is ignored")
    void userIdInBodyIgnored() throws Exception {
        UserSession other = UserSession.create(mvc, json);
        Map<String, Object> body = task("Mine");
        body.put("userId", me.user.get("id").asText());
        String id = other.read(other.post("/api/v1/tasks", body)).get("id").asText();
        assertThat(other.get("/api/v1/tasks/" + id).getStatus()).isEqualTo(200);
        assertThat(me.get("/api/v1/tasks/" + id).getStatus()).isEqualTo(404);
    }
}
