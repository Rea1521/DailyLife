package com.dailylife.habits;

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

import java.time.LocalDate;

/** FR-HAB: habits, check-ins and streaks through the API. */
class HabitApiTest extends IntegrationTest {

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
    @DisplayName("Checking in builds a streak; unchecking today keeps yesterday's")
    void checkIn() throws Exception {
        JsonNode h = created("/api/v1/habits", Map.of("name", "Read 20 pages"));
        String id = h.get("id").asText();
        LocalDate today = LocalDate.parse(h.get("today").asText());
        assertThat(h.get("frequency").asText()).isEqualTo("DAILY");
        assertThat(h.get("doneToday").asBoolean()).isFalse();

        h = me.read(me.put("/api/v1/habits/" + id + "/logs/" + today));
        assertThat(h.get("doneToday").asBoolean()).isTrue();
        assertThat(h.get("currentStreak").asInt()).isEqualTo(1);
        assertThat(h.get("weekCount").asInt()).isGreaterThanOrEqualTo(1);
        me.put("/api/v1/habits/" + id + "/logs/" + today);                                  // idempotent
        h = me.read(me.put("/api/v1/habits/" + id + "/logs/" + today.minusDays(1)));
        assertThat(h.get("currentStreak").asInt()).isEqualTo(2);
        assertThat(h.get("recentDates")).hasSize(2);

        h = me.read(me.delete("/api/v1/habits/" + id + "/logs/" + today));
        assertThat(h.get("doneToday").asBoolean()).isFalse();
        assertThat(h.get("currentStreak").asInt()).isEqualTo(1);
        assertThat(h.get("bestStreak").asInt()).isEqualTo(1);
        assertThat(me.put("/api/v1/habits/" + id + "/logs/" + today.plusDays(1)).getStatus()).isEqualTo(422);
    }

    @Test
    @DisplayName("Weekly habits count weeks; archived habits leave the default list")
    void weeklyAndArchive() throws Exception {
        JsonNode h = created("/api/v1/habits", Map.of("name", "Gym", "frequency", "WEEKLY", "targetPerWeek", 3));
        String id = h.get("id").asText();
        assertThat(h.get("targetPerWeek").asInt()).isEqualTo(3);
        assertThat(h.get("streakUnit").asText()).isEqualTo("weeks");
        assertThat(created("/api/v1/habits", Map.of("name", "Water")).get("targetPerWeek").asInt()).isEqualTo(7);

        me.patch("/api/v1/habits/" + id, Map.of("archived", true));
        assertThat(me.read(me.get("/api/v1/habits"))).hasSize(1);
        assertThat(me.read(me.get("/api/v1/habits?archived=true"))).hasSize(2);
        assertThat(me.post("/api/v1/habits", Map.of("frequency", "DAILY")).getStatus()).isEqualTo(422);

        UserSession other = UserSession.create(mvc, json);
        assertThat(other.put("/api/v1/habits/" + id + "/logs/" + h.get("today").asText()).getStatus()).isEqualTo(404);
        assertThat(me.delete("/api/v1/habits/" + id).getStatus()).isEqualTo(204);
    }
}
