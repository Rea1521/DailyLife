package com.dailylife.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dailylife.support.Api;
import com.dailylife.support.IntegrationTest;
import com.dailylife.support.RecordingMailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/** Acceptance tests for US-AUTH-01..03 (TC-001..TC-008, TC-SEC-04). */
class AuthFlowTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RecordingMailService mail;
    Api api;

    @BeforeEach
    void setUp() {
        api = new Api(mvc, json);
    }

    @Test
    @DisplayName("TC-001 register with valid details returns 201 and never echoes the password")
    void registerValid() throws Exception {
        String email = Api.uniqueEmail();
        MockHttpServletResponse res = api.register(email, Api.STRONG_PASSWORD);
        assertThat(res.getStatus()).isEqualTo(201);
        JsonNode body = api.read(res);
        assertThat(body.get("email").asText()).isEqualTo(email);
        assertThat(body.get("timezone").asText()).isEqualTo("Africa/Johannesburg");
        assertThat(res.getContentAsString()).doesNotContain(Api.STRONG_PASSWORD).doesNotContain("password");
    }

    @Test
    @DisplayName("TC-002 register with an existing email in different case returns 409")
    void registerDuplicate() throws Exception {
        String email = Api.uniqueEmail();
        api.register(email, Api.STRONG_PASSWORD);
        MockHttpServletResponse res = api.register(email.toUpperCase(), Api.STRONG_PASSWORD);
        assertThat(res.getStatus()).isEqualTo(409);
        assertThat(api.read(res).get("error").asText()).isEqualTo("EMAIL_IN_USE");
    }

    @Test
    @DisplayName("TC-003 short or common passwords return 422 with a field error")
    void registerWeakPassword() throws Exception {
        MockHttpServletResponse shortPw = api.register(Api.uniqueEmail(), "short1");
        assertThat(shortPw.getStatus()).isEqualTo(422);
        assertThat(api.read(shortPw).get("details").get(0).get("field").asText()).isEqualTo("password");

        MockHttpServletResponse common = api.register(Api.uniqueEmail(), "password123");
        assertThat(common.getStatus()).isEqualTo(422);
    }

    @Test
    @DisplayName("Register with missing fields returns 422 listing each field")
    void registerMissingFields() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details.length()").value(3));
    }

    @Test
    @DisplayName("TC-004 web login returns an access token and sets an httpOnly refresh cookie")
    void webLogin() throws Exception {
        String email = Api.uniqueEmail();
        api.register(email, Api.STRONG_PASSWORD);
        MockHttpServletResponse res = api.login(email, Api.STRONG_PASSWORD, false);
        assertThat(res.getStatus()).isEqualTo(200);
        JsonNode body = api.read(res);
        assertThat(body.get("accessToken").asText()).isNotBlank();
        assertThat(body.get("expiresIn").asLong()).isEqualTo(900);
        assertThat(body.has("refreshToken")).isFalse();
        String setCookie = res.getHeader("Set-Cookie");
        assertThat(setCookie).contains("dl_refresh=").contains("HttpOnly").contains("SameSite=Strict")
                .contains("Path=/api/v1/auth");
    }

    @Test
    @DisplayName("Mobile login returns the refresh token in the body and sets no cookie")
    void mobileLogin() throws Exception {
        JsonNode body = api.newMobileSession();
        assertThat(body.get("refreshToken").asText()).isNotBlank();
        assertThat(body.get("user").get("email").asText()).contains("@example.com");
    }

    @Test
    @DisplayName("TC-005 wrong password gives a generic 401; the 6th attempt in a minute gives 429")
    void wrongPasswordAndRateLimit() throws Exception {
        String email = Api.uniqueEmail();
        api.register(email, Api.STRONG_PASSWORD);
        for (int i = 0; i < 5; i++) {
            MockHttpServletResponse res = api.login(email, "wrong-password-123", false);
            assertThat(res.getStatus()).isEqualTo(401);
            assertThat(api.read(res).get("message").asText()).isEqualTo("Email or password is incorrect.");
        }
        assertThat(api.login(email, "wrong-password-123", false).getStatus()).isEqualTo(429);
    }

    @Test
    @DisplayName("Unknown email gives the same 401 as a wrong password")
    void unknownEmail() throws Exception {
        MockHttpServletResponse res = api.login(Api.uniqueEmail(), "whatever-password", false);
        assertThat(res.getStatus()).isEqualTo(401);
        assertThat(api.read(res).get("message").asText()).isEqualTo("Email or password is incorrect.");
    }

    @Test
    @DisplayName("Mobile refresh rotates the token; the old one stops working")
    void mobileRefreshRotates() throws Exception {
        String first = api.newMobileSession().get("refreshToken").asText();
        MockHttpServletResponse res = refreshMobile(first);
        assertThat(res.getStatus()).isEqualTo(200);
        String second = api.read(res).get("refreshToken").asText();
        assertThat(second).isNotEqualTo(first);
        assertThat(refreshMobile(second).getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("TC-006 reusing a spent refresh token revokes every session of that user")
    void reuseDetection() throws Exception {
        String first = api.newMobileSession().get("refreshToken").asText();
        String second = api.read(refreshMobile(first)).get("refreshToken").asText();

        assertThat(refreshMobile(first).getStatus()).isEqualTo(401);   // reuse of spent token
        assertThat(refreshMobile(second).getStatus()).isEqualTo(401);  // whole family revoked
    }

    @Test
    @DisplayName("TC-SEC-04 web refresh needs the cookie plus X-CSRF and an allowed Origin")
    void webRefreshCsrf() throws Exception {
        String email = Api.uniqueEmail();
        api.register(email, Api.STRONG_PASSWORD);
        Cookie cookie = api.login(email, Api.STRONG_PASSWORD, false).getCookie("dl_refresh");
        assertThat(cookie).isNotNull();

        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("CSRF_HEADER_MISSING"));

        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie).header("X-CSRF", "1")
                        .header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden());

        MockHttpServletResponse ok = mvc.perform(post("/api/v1/auth/refresh").cookie(cookie)
                        .header("X-CSRF", "1").header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertThat(api.read(ok).get("accessToken").asText()).isNotBlank();
        assertThat(ok.getCookie("dl_refresh").getValue()).isNotEqualTo(cookie.getValue());
    }

    @Test
    @DisplayName("Refresh without any token returns 401")
    void refreshWithoutToken() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Logout revokes the refresh token")
    void logout() throws Exception {
        String refresh = api.newMobileSession().get("refreshToken").asText();
        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("refreshToken", refresh))))
                .andExpect(status().isNoContent());
        assertThat(refreshMobile(refresh).getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("TC-008 forgot-password answers 202 the same way for unknown emails, and sends nothing")
    void forgotUnknown() throws Exception {
        String email = Api.uniqueEmail();
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("email", email))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").exists());
        assertThat(mail.countTo(email)).isZero();
    }

    @Test
    @DisplayName("Password reset: link works once, revokes old sessions, and the new password logs in")
    void resetFlow() throws Exception {
        String email = Api.uniqueEmail();
        api.register(email, Api.STRONG_PASSWORD);
        String oldRefresh = api.read(api.login(email, Api.STRONG_PASSWORD, true)).get("refreshToken").asText();

        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("email", email))))
                .andExpect(status().isAccepted());
        String token = extractToken(mail.lastTo(email).orElseThrow().body());

        String newPassword = "a-brand-new-passphrase";
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("token", token, "password", newPassword))))
                .andExpect(status().isNoContent());

        assertThat(refreshMobile(oldRefresh).getStatus()).isEqualTo(401);
        assertThat(api.login(email, Api.STRONG_PASSWORD, false).getStatus()).isEqualTo(401);
        assertThat(api.login(email, newPassword, false).getStatus()).isEqualTo(200);

        // TC-007: the same link cannot be used twice
        mvc.perform(post("/api/v1/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("token", token, "password", "yet-another-passphrase"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("RESET_LINK_INVALID"));
    }

    @Test
    @DisplayName("Protected endpoints return 401 without a token and 200 with one")
    void protectedEndpoint() throws Exception {
        mvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        String access = api.newMobileSession().get("accessToken").asText();
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").exists());

        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Health endpoint is public and does not need the database")
    void health() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    private MockHttpServletResponse refreshMobile(String refreshToken) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(api.body(Map.of("refreshToken", refreshToken))))
                .andReturn().getResponse();
    }

    private static String extractToken(String mailBody) {
        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(mailBody);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }
}
