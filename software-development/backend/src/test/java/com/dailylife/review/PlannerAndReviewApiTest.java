package com.dailylife.review;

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

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

/** FR-PLAN (suggest, then accept) and FR-REVIEW through the API. */
class PlannerAndReviewApiTest extends IntegrationTest {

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
    @DisplayName("The planner suggests a slot that avoids events; accepting blocks the time and links the task")
    void planAndAccept() throws Exception {
        LocalDate day = LocalDate.now(ZoneOffset.UTC).plusDays(2);
        String eventStart = day + "T09:00:00Z";
        String eventEnd = day + "T11:00:00Z";
        created("/api/v1/events", Map.of("title", "Lecture", "startAt", eventStart, "endAt", eventEnd));
        String taskId = created("/api/v1/tasks", Map.of("title", "Write report", "dueAt", day + "T12:00:00Z",
                "priority", "HIGH", "estimatedMinutes", 60)).get("id").asText();

        JsonNode plan = me.read(me.get("/api/v1/planner/day?date=" + day));
        assertThat(plan.get("blocks")).hasSize(1);
        JsonNode block = plan.get("blocks").get(0);
        assertThat(block.get("taskId").asText()).isEqualTo(taskId);
        Instant start = Instant.parse(block.get("startAt").asText());
        Instant end = Instant.parse(block.get("endAt").asText());
        assertThat(Duration.between(start, end)).isEqualTo(Duration.ofMinutes(60));
        boolean overlapsLecture = start.isBefore(Instant.parse(eventEnd)) && end.isAfter(Instant.parse(eventStart));
        assertThat(overlapsLecture).isFalse();
        assertThat(me.read(me.get("/api/v1/tasks/" + taskId + "/events"))).isEmpty();   // nothing saved yet

        var accepted = me.post("/api/v1/planner/day/accept", Map.of("blocks", java.util.List.of(
                Map.of("taskId", taskId, "startAt", block.get("startAt").asText(), "endAt", block.get("endAt").asText()))));
        assertThat(accepted.getStatus()).as(accepted.getContentAsString()).isEqualTo(200);
        JsonNode linked = me.read(me.get("/api/v1/tasks/" + taskId + "/events"));
        assertThat(linked).hasSize(1);
        assertThat(linked.get(0).get("title").asText()).isEqualTo("Write report");

        // Already blocked: it is not suggested twice.
        assertThat(me.read(me.get("/api/v1/planner/day?date=" + day)).get("blocks")).isEmpty();
        assertThat(me.post("/api/v1/planner/day/accept", Map.of("blocks", java.util.List.of())).getStatus()).isEqualTo(422);
    }

    @Test
    @DisplayName("The weekly review counts what was completed and gathers the other modules")
    void weeklyReview() throws Exception {
        String done = created("/api/v1/tasks", Map.of("title", "Finished thing", "dueAt", inDays(1))).get("id").asText();
        me.post("/api/v1/tasks/" + done + "/complete", null);
        created("/api/v1/habits", Map.of("name", "Stretch"));
        created("/api/v1/goals", Map.of("title", "Learn to drive"));
        created("/api/v1/inbox", Map.of("text", "Sort me"));
        created("/api/v1/responsibilities", Map.of("name", "Electricity", "dueAt", inDays(2)));

        JsonNode r = me.read(me.get("/api/v1/review/weekly"));
        assertThat(r.get("currentWeek").asBoolean()).isTrue();
        assertThat(r.get("completedCount").asInt()).isEqualTo(1);
        int sum = 0;
        for (JsonNode n : r.get("completedByDay")) sum += n.asInt();
        assertThat(r.get("completedByDay")).hasSize(7);
        assertThat(sum).isEqualTo(1);
        assertThat(r.get("completed").get(0).get("title").asText()).isEqualTo("Finished thing");
        assertThat(r.get("habits")).hasSize(1);
        assertThat(r.get("goals")).hasSize(1);
        assertThat(r.get("responsibilitiesDue")).hasSize(1);
        assertThat(r.get("inboxWaiting").asLong()).isEqualTo(1);

        JsonNode last = me.read(me.get("/api/v1/review/weekly?date=" + LocalDate.parse(r.get("weekStart").asText()).minusDays(1)));
        assertThat(last.get("currentWeek").asBoolean()).isFalse();
        assertThat(last.get("completedCount").asInt()).isZero();
    }
}
