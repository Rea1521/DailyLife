package com.dailylife.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dailylife.support.Api;
import com.dailylife.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** US-AUTH-04: profile and settings (FR-AUTH-07, FR-AUTH-08). */
class UserProfileTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    Api api;
    String bearer;
    String refresh;

    @BeforeEach
    void setUp() throws Exception {
        api = new Api(mvc, json);
        JsonNode session = api.newMobileSession();
        bearer = "Bearer " + session.get("accessToken").asText();
        refresh = session.get("refreshToken").asText();
    }

    @Test
    @DisplayName("Default settings: Johannesburg timezone, system theme, push and email on")
    void defaultSettings() throws Exception {
        mvc.perform(get("/api/v1/users/me/settings").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value("Africa/Johannesburg"))
                .andExpect(jsonPath("$.theme").value("SYSTEM"))
                .andExpect(jsonPath("$.pushEnabled").value(true))
                .andExpect(jsonPath("$.defaultReminderMinutes").value(30));
    }

    @Test
    @DisplayName("Settings update changes only the fields sent; the profile reflects the new timezone")
    void updateSettings() throws Exception {
        mvc.perform(patch("/api/v1/users/me/settings").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("timezone", "Europe/London", "theme", "DARK"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value("Europe/London"))
                .andExpect(jsonPath("$.theme").value("DARK"))
                .andExpect(jsonPath("$.emailEnabled").value(true));

        mvc.perform(get("/api/v1/users/me").header("Authorization", bearer))
                .andExpect(jsonPath("$.timezone").value("Europe/London"));
    }

    @Test
    @DisplayName("An unknown timezone is rejected with 422 on the timezone field")
    void invalidTimezone() throws Exception {
        mvc.perform(patch("/api/v1/users/me/settings").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("timezone", "Mars/Olympus_Mons"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details[0].field").value("timezone"));
    }

    @Test
    @DisplayName("Profile name can be updated")
    void updateName() throws Exception {
        mvc.perform(patch("/api/v1/users/me").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("name", "Thandi"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Thandi"));
    }

    @Test
    @DisplayName("Changing password needs the current one and revokes existing sessions")
    void changePassword() throws Exception {
        mvc.perform(post("/api/v1/users/me/password").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("currentPassword", "not-my-password", "newPassword", "another-good-passphrase"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details[0].field").value("currentPassword"));

        mvc.perform(post("/api/v1/users/me/password").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("currentPassword", Api.STRONG_PASSWORD, "newPassword", "another-good-passphrase"))))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("refreshToken", refresh))))
                .andExpect(status().isUnauthorized());
    }
}
