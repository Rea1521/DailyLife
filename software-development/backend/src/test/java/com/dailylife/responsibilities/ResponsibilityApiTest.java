package com.dailylife.responsibilities;

import static org.assertj.core.api.Assertions.assertThat;

import com.dailylife.support.IntegrationTest;
import com.dailylife.support.UserSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

/** FR-RESP: recurring life responsibilities with history, backed by tasks. */
class ResponsibilityApiTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    UserSession me;

    @BeforeEach
    void setUp() throws Exception {
        me = UserSession.create(mvc, json);
    }

    private static String inDays(long days) {
        return OffsetDateTime.now(ZoneOffset.UTC).plusDays(days).truncatedTo(ChronoUnit.MINUTES).toString();
    }

    private JsonNode created(String path, Object body) throws Exception {
        var res = me.post(path, body);
        assertThat(res.getStatus()).as(res.getContentAsString()).isEqualTo(201);
        return me.read(res);
    }


    @Test
    @DisplayName("A monthly responsibility shows as a task, moves on when done and keeps history")
    void monthly() throws Exception {
        String due = inDays(3);
        JsonNode r = created("/api/v1/responsibilities", Map.of("name", "Pay rent", "category", "HOUSING",
                "amount", 4500.00, "dueAt", due, "rrule", "FREQ=MONTHLY", "reminderDaysBefore", 1));
        String id = r.get("id").asText();
        String taskId = r.get("taskId").asText();
        assertThat(Instant.parse(r.get("nextDueAt").asText())).isEqualTo(OffsetDateTime.parse(due).toInstant());
        assertThat(r.get("rrule").asText()).isEqualTo("FREQ=MONTHLY");
        assertThat(r.get("history")).isEmpty();
        assertThat(me.read(me.get("/api/v1/tasks/" + taskId)).get("title").asText()).isEqualTo("Pay rent");
        assertThat(me.read(me.get("/api/v1/reminders?taskId=" + taskId))).hasSize(1);

        r = me.read(me.post("/api/v1/responsibilities/" + id + "/done", null));
        String nextTaskId = r.get("taskId").asText();
        assertThat(nextTaskId).isNotEqualTo(taskId);
        assertThat(Instant.parse(r.get("nextDueAt").asText())).isAfter(OffsetDateTime.parse(due).toInstant());
        assertThat(r.get("history")).hasSize(1);
        assertThat(r.get("history").get(0).get("skipped").asBoolean()).isFalse();
        assertThat(r.has("lastDoneAt")).isTrue();
        assertThat(me.read(me.get("/api/v1/reminders?taskId=" + nextTaskId))).hasSize(1);   // reminder followed

        // Completing or skipping it from the task list is recorded as well.
        me.post("/api/v1/tasks/" + nextTaskId + "/skip", null);
        r = me.read(me.get("/api/v1/responsibilities/" + id));
        assertThat(r.get("history")).hasSize(2);
        assertThat(r.get("history").get(0).get("skipped").asBoolean()).isTrue();
        String thirdTaskId = r.get("taskId").asText();

        assertThat(me.delete("/api/v1/responsibilities/" + id).getStatus()).isEqualTo(204);
        assertThat(me.get("/api/v1/tasks/" + thirdTaskId).getStatus()).isEqualTo(404);
        assertThat(me.read(me.get("/api/v1/responsibilities"))).isEmpty();
    }

    @Test
    @DisplayName("A one-off is finished when done and can be scheduled again; details can be edited")
    void oneOff() throws Exception {
        JsonNode r = created("/api/v1/responsibilities", Map.of("name", "Renew car licence", "dueAt", inDays(10)));
        String id = r.get("id").asText();
        assertThat(r.get("category").asText()).isEqualTo("OTHER");

        r = me.read(me.patch("/api/v1/responsibilities/" + id, Map.of("name", "Renew car licence disc",
                "category", "TRANSPORT", "amount", 720)));
        assertThat(r.get("category").asText()).isEqualTo("TRANSPORT");
        assertThat(me.read(me.get("/api/v1/tasks/" + r.get("taskId").asText())).get("title").asText())
                .isEqualTo("Renew car licence disc");

        r = me.read(me.post("/api/v1/responsibilities/" + id + "/done", null));
        assertThat(r.has("nextDueAt")).isFalse();
        assertThat(r.get("history")).hasSize(1);
        assertThat(me.post("/api/v1/responsibilities/" + id + "/done", null).getStatus()).isEqualTo(409);

        r = me.read(me.patch("/api/v1/responsibilities/" + id, Map.of("dueAt", inDays(365))));
        assertThat(r.has("nextDueAt")).isTrue();
    }

    @Test
    @DisplayName("Validation and other users' responsibilities")
    void validationIsolation() throws Exception {
        assertThat(me.post("/api/v1/responsibilities", Map.of("name", "No date")).getStatus()).isEqualTo(422);
        assertThat(me.post("/api/v1/responsibilities", Map.of("name", "Bad", "dueAt", inDays(1), "amount", -5))
                .getStatus()).isEqualTo(422);
        String id = created("/api/v1/responsibilities", Map.of("name", "Electricity", "dueAt", inDays(5)))
                .get("id").asText();
        UserSession other = UserSession.create(mvc, json);
        assertThat(other.get("/api/v1/responsibilities/" + id).getStatus()).isEqualTo(404);
        assertThat(other.post("/api/v1/responsibilities/" + id + "/done", null).getStatus()).isEqualTo(404);
        assertThat(other.read(other.get("/api/v1/responsibilities"))).isEmpty();
    }
}
