package com.dailylife.goals;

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


/** FR-GOAL: goals, milestones, linked tasks and progress. */
class GoalApiTest extends IntegrationTest {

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
    @DisplayName("Progress counts finished milestones and completed linked tasks")
    void progress() throws Exception {
        String goalId = created("/api/v1/goals", Map.of("title", "Move into my own place", "targetDate", "2027-01-31"))
                .get("id").asText();
        JsonNode g = me.read(me.post("/api/v1/goals/" + goalId + "/milestones", Map.of("title", "Save the deposit")));
        String milestoneId = g.get("milestones").get(0).get("id").asText();
        me.post("/api/v1/goals/" + goalId + "/milestones", Map.of("title", "Sign the lease"));
        g = me.read(me.post("/api/v1/goals/" + goalId + "/tasks", Map.of("title", "Book a viewing", "dueAt", inDays(2))));
        String taskId = g.get("tasks").get(0).get("id").asText();
        assertThat(g.get("progress").asInt()).isZero();
        assertThat(g.get("stepsTotal").asInt()).isEqualTo(3);

        g = me.read(me.patch("/api/v1/goals/" + goalId + "/milestones/" + milestoneId, Map.of("done", true)));
        assertThat(g.get("progress").asInt()).isEqualTo(33);
        me.post("/api/v1/tasks/" + taskId + "/complete", null);
        g = me.read(me.get("/api/v1/goals/" + goalId));
        assertThat(g.get("progress").asInt()).isEqualTo(67);
        assertThat(g.get("stepsDone").asInt()).isEqualTo(2);
        assertThat(me.read(me.get("/api/v1/tasks/" + taskId)).get("goalId").asText()).isEqualTo(goalId);
        assertThat(me.read(me.get("/api/v1/goals?status=ACTIVE"))).hasSize(1);
    }

    @Test
    @DisplayName("An existing task can be linked and unlinked; deleting the goal keeps the task")
    void linkAndDelete() throws Exception {
        String goalId = created("/api/v1/goals", Map.of("title", "Get fit")).get("id").asText();
        String taskId = created("/api/v1/tasks", Map.of("title", "Join the gym")).get("id").asText();
        JsonNode g = me.read(me.put("/api/v1/goals/" + goalId + "/tasks/" + taskId));
        assertThat(g.get("tasks")).hasSize(1);
        g = me.read(me.delete("/api/v1/goals/" + goalId + "/tasks/" + taskId));
        assertThat(g.get("tasks")).isEmpty();

        me.put("/api/v1/goals/" + goalId + "/tasks/" + taskId);
        assertThat(me.delete("/api/v1/goals/" + goalId).getStatus()).isEqualTo(204);
        JsonNode task = me.read(me.get("/api/v1/tasks/" + taskId));
        assertThat(task.get("title").asText()).isEqualTo("Join the gym");
        assertThat(task.has("goalId")).isFalse();
    }

    @Test
    @DisplayName("Status changes, validation and other users' goals")
    void statusValidationIsolation() throws Exception {
        String goalId = created("/api/v1/goals", Map.of("title", "Graduate")).get("id").asText();
        assertThat(me.read(me.patch("/api/v1/goals/" + goalId, Map.of("status", "ACHIEVED"))).get("status").asText())
                .isEqualTo("ACHIEVED");
        assertThat(me.read(me.get("/api/v1/goals?status=ACTIVE"))).isEmpty();
        assertThat(me.post("/api/v1/goals", Map.of("description", "no title")).getStatus()).isEqualTo(422);
        assertThat(me.patch("/api/v1/goals/" + goalId, Map.of("status", "DONE")).getStatus()).isEqualTo(422);

        UserSession other = UserSession.create(mvc, json);
        String theirTask = other.read(other.post("/api/v1/tasks", Map.of("title", "Theirs"))).get("id").asText();
        assertThat(other.get("/api/v1/goals/" + goalId).getStatus()).isEqualTo(404);
        assertThat(other.post("/api/v1/goals/" + goalId + "/milestones", Map.of("title", "x")).getStatus()).isEqualTo(404);
        assertThat(me.put("/api/v1/goals/" + goalId + "/tasks/" + theirTask).getStatus()).isEqualTo(404);
    }
}
