package com.dailylife.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/** Small helpers so tests read like the acceptance criteria. */
public final class Api {

    public static final String STRONG_PASSWORD = "correct-horse-battery";

    private final MockMvc mvc;
    private final ObjectMapper json;

    public Api(MockMvc mvc, ObjectMapper json) {
        this.mvc = mvc;
        this.json = json;
    }

    public static String uniqueEmail() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    public String body(Object o) throws Exception {
        return json.writeValueAsString(o);
    }

    public JsonNode read(MockHttpServletResponse res) throws Exception {
        return json.readTree(res.getContentAsString());
    }

    public MockHttpServletResponse register(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", "Test User", "email", email, "password", password))))
                .andReturn().getResponse();
    }

    public MockHttpServletResponse login(String email, String password, boolean mobile) throws Exception {
        var req = post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("email", email, "password", password)));
        if (mobile) {
            req.header("X-Client", "mobile");
        }
        return mvc.perform(req).andReturn().getResponse();
    }

    /** Registers and logs in a mobile client; returns the token response. */
    public JsonNode newMobileSession() throws Exception {
        String email = uniqueEmail();
        register(email, STRONG_PASSWORD);
        return read(login(email, STRONG_PASSWORD, true));
    }
}
