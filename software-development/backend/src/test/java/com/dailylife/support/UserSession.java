package com.dailylife.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** A logged-in test user that calls the API with its own bearer token. */
public final class UserSession {

    private final MockMvc mvc;
    private final ObjectMapper json;
    private final String bearer;
    public final JsonNode user;

    private UserSession(MockMvc mvc, ObjectMapper json, JsonNode session) {
        this.mvc = mvc;
        this.json = json;
        this.bearer = "Bearer " + session.get("accessToken").asText();
        this.user = session.get("user");
    }

    public static UserSession create(MockMvc mvc, ObjectMapper json) throws Exception {
        return new UserSession(mvc, json, new Api(mvc, json).newMobileSession());
    }

    public MockHttpServletResponse get(String path) throws Exception {
        return send(MockMvcRequestBuilders.get(path), null);
    }

    public MockHttpServletResponse post(String path, Object body) throws Exception {
        return send(MockMvcRequestBuilders.post(path), body);
    }

    public MockHttpServletResponse patch(String path, Object body) throws Exception {
        return send(MockMvcRequestBuilders.patch(path), body);
    }

    public MockHttpServletResponse put(String path) throws Exception {
        return send(MockMvcRequestBuilders.put(path), null);
    }

    public MockHttpServletResponse delete(String path) throws Exception {
        return send(MockMvcRequestBuilders.delete(path), null);
    }

    public MockHttpServletResponse delete(String path, Object body) throws Exception {
        return send(MockMvcRequestBuilders.delete(path), body);
    }

    public JsonNode read(MockHttpServletResponse res) throws Exception {
        return json.readTree(res.getContentAsString());
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder req, Object body) throws Exception {
        req.header("Authorization", bearer);
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(req).andReturn().getResponse();
    }
}
