package com.dailylife.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.dailylife.support.Api;
import com.dailylife.support.IntegrationTest;
import com.dailylife.support.MutableClock;
import com.dailylife.support.RecordingMailService;
import com.dailylife.support.UserSession;
import com.dailylife.user.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** FR-AUTH-09 export, FR-AUTH-10 deletion (SADS 8.4, TC-024). */
class AccountApiTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MutableClock clock;
    @Autowired RecordingMailService mail;
    @Autowired UserService users;

    @AfterEach
    void resetClock() {
        clock.reset();
    }

    private Api api() {
        return new Api(mvc, json);
    }

    private String restoreToken(String email) {
        String body = mail.lastTo(email).orElseThrow().body();
        Matcher m = Pattern.compile("restore-account\\?token=([A-Za-z0-9_-]+)").matcher(body);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    @Test
    @DisplayName("FR-AUTH-09 export contains profile, settings, tasks, events, notes and reminders, never secrets")
    void export() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String due = OffsetDateTime.now(ZoneOffset.UTC).plusDays(1).withNano(0).toString();
        String taskId = me.read(me.post("/api/v1/tasks", Map.of("title", "Exported task", "dueAt", due)))
                .get("id").asText();
        me.post("/api/v1/reminders", Map.of("taskId", taskId, "offsetMinutes", 30));
        me.post("/api/v1/notes", Map.of("title", "Exported note"));
        me.post("/api/v1/events", Map.of("title", "Exported event", "startAt", due,
                "endAt", OffsetDateTime.parse(due).plusHours(1).toString()));

        var res = me.get("/api/v1/users/me/export");
        assertThat(res.getStatus()).isEqualTo(200);
        assertThat(res.getHeader("Content-Disposition")).contains("dailylife-export-");
        JsonNode e = me.read(res);
        assertThat(e.get("profile").get("email").asText()).isEqualTo(me.user.get("email").asText());
        assertThat(e.get("settings")).isNotNull();
        assertThat(e.get("tasks")).hasSize(1);
        assertThat(e.get("events")).hasSize(1);
        assertThat(e.get("notes")).hasSize(1);
        assertThat(e.get("reminders")).hasSize(1);
        assertThat(res.getContentAsString()).doesNotContain("passwordHash").doesNotContain("tokenHash");
    }

    @Test
    @DisplayName("Deleting the account needs the correct password")
    void wrongPassword() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        var res = me.delete("/api/v1/users/me", Map.of("password", "not-my-password"));
        assertThat(res.getStatus()).isEqualTo(422);
        assertThat(me.read(res).get("details").get(0).get("field").asText()).isEqualTo("password");
    }

    @Test
    @DisplayName("SADS 8.4 delete signs the user out; the emailed link restores the account")
    void deleteAndRestore() throws Exception {
        String email = Api.uniqueEmail();
        api().register(email, Api.STRONG_PASSWORD);
        JsonNode session = api().read(api().login(email, Api.STRONG_PASSWORD, true));
        String refresh = session.get("refreshToken").asText();
        UserSession me = UserSession.create(mvc, json);   // unrelated user stays untouched
        var bearer = "Bearer " + session.get("accessToken").asText();

        var del = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/users/me").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("password", Api.STRONG_PASSWORD))))
                .andReturn().getResponse();
        assertThat(del.getStatus()).isEqualTo(204);

        assertThat(api().login(email, Api.STRONG_PASSWORD, true).getStatus()).isEqualTo(401);
        var refreshed = mvc.perform(post("/api/v1/auth/refresh").header("X-Client", "mobile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("refreshToken", refresh))))
                .andReturn().getResponse();
        assertThat(refreshed.getStatus()).isEqualTo(401);

        String token = restoreToken(email);
        var restored = mvc.perform(post("/api/v1/auth/restore-account").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("token", token))))
                .andReturn().getResponse();
        assertThat(restored.getStatus()).isEqualTo(200);
        assertThat(api().login(email, Api.STRONG_PASSWORD, true).getStatus()).isEqualTo(200);

        var again = mvc.perform(post("/api/v1/auth/restore-account").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("token", token))))
                .andReturn().getResponse();
        assertThat(again.getStatus()).isEqualTo(400);
        assertThat(me.get("/api/v1/users/me").getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("TC-024 after the 30-day grace period the account is purged and the email can register again")
    void purgeAfterGrace() throws Exception {
        String email = Api.uniqueEmail();
        api().register(email, Api.STRONG_PASSWORD);
        String access = api().read(api().login(email, Api.STRONG_PASSWORD, true)).get("accessToken").asText();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete("/api/v1/users/me").header("Authorization", "Bearer " + access)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("password", Api.STRONG_PASSWORD))));

        assertThat(api().register(email, Api.STRONG_PASSWORD).getStatus()).isEqualTo(409);   // still held

        clock.advance(Duration.ofDays(31));
        assertThat(users.purgeDeletedAccounts()).isGreaterThanOrEqualTo(1);
        clock.reset();

        assertThat(api().register(email, Api.STRONG_PASSWORD).getStatus()).isEqualTo(201);
    }
}
