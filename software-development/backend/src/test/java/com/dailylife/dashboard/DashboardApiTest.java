package com.dailylife.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import com.dailylife.support.IntegrationTest;
import com.dailylife.support.UserSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** US-DASH-01 (FR-DASH-01..04, BR-16, TC-023). */
class DashboardApiTest extends IntegrationTest {

    private static final ZoneId JHB = ZoneId.of("Africa/Johannesburg");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private static String at(LocalDate d, int hour) {
        return ZonedDateTime.of(d, LocalTime.of(hour, 0), JHB).toOffsetDateTime().toString();
    }

    @Test
    @DisplayName("Empty account: zero counts, empty lists, today's date in the user's timezone")
    void emptyDashboard() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        JsonNode d = me.read(me.get("/api/v1/dashboard/today"));
        assertThat(d.get("date").asText()).isEqualTo(LocalDate.now(JHB).toString());
        assertThat(d.get("timezone").asText()).isEqualTo("Africa/Johannesburg");
        assertThat(d.get("tasks").get("dueToday").asInt()).isZero();
        assertThat(d.get("todayTasks")).isEmpty();
        assertThat(d.get("partial").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("Counts: 2 due today (1 done) and 1 overdue from yesterday")
    void counts() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        LocalDate today = LocalDate.now(JHB);
        me.post("/api/v1/tasks", Map.of("title", "Today A", "dueAt", at(today, 12)));
        String b = me.read(me.post("/api/v1/tasks", Map.of("title", "Today B", "dueAt", at(today, 13))))
                .get("id").asText();
        me.post("/api/v1/tasks/" + b + "/complete", null);
        me.post("/api/v1/tasks", Map.of("title", "Yesterday", "dueAt", at(today.minusDays(1), 12)));
        me.post("/api/v1/tasks", Map.of("title", "Tomorrow", "dueAt", at(today.plusDays(1), 12)));
        me.post("/api/v1/tasks", Map.of("title", "No date"));

        JsonNode d = me.read(me.get("/api/v1/dashboard/today"));
        JsonNode c = d.get("tasks");
        assertThat(c.get("dueToday").asInt()).isEqualTo(2);
        assertThat(c.get("completedToday").asInt()).isEqualTo(1);
        assertThat(c.get("remainingToday").asInt()).isEqualTo(1);
        assertThat(c.get("overdue").asInt()).isEqualTo(1);
        assertThat(d.get("todayTasks")).hasSize(2);
        assertThat(d.get("overdueTasks").get(0).get("title").asText()).isEqualTo("Yesterday");
    }

    @Test
    @DisplayName("Upcoming events (now to end of tomorrow) and pinned notes appear on the dashboard")
    void eventsAndNotes() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        java.time.OffsetDateTime soon = java.time.OffsetDateTime.now(JHB).plusHours(2).withNano(0);
        me.post("/api/v1/events", Map.of("title", "Appointment", "startAt", soon.toString(),
                "endAt", soon.plusHours(1).toString()));
        me.post("/api/v1/events", Map.of("title", "Next week", "startAt", soon.plusDays(7).toString(),
                "endAt", soon.plusDays(7).plusHours(1).toString()));
        me.post("/api/v1/notes", Map.of("title", "Wi-Fi code", "pinned", true));
        me.post("/api/v1/notes", Map.of("title", "Not pinned"));

        JsonNode d = me.read(me.get("/api/v1/dashboard/today"));
        assertThat(d.get("upcomingEvents")).hasSize(1);
        assertThat(d.get("upcomingEvents").get(0).get("title").asText()).isEqualTo("Appointment");
        assertThat(d.get("pinnedNotes")).hasSize(1);
        assertThat(d.get("pinnedNotes").get(0).get("title").asText()).isEqualTo("Wi-Fi code");
        assertThat(d.get("partial").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("BR-16 'today' follows the user's timezone setting")
    void followsTimezone() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        me.patch("/api/v1/users/me/settings", Map.of("timezone", "Pacific/Auckland"));
        JsonNode d = me.read(me.get("/api/v1/dashboard/today"));
        assertThat(d.get("date").asText()).isEqualTo(LocalDate.now(ZoneId.of("Pacific/Auckland")).toString());
    }

    @Test
    @DisplayName("The dashboard requires authentication")
    void requiresAuth() throws Exception {
        assertThat(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/v1/dashboard/today")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }
}
