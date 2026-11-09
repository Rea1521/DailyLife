package com.dailylife.notes;

import static org.assertj.core.api.Assertions.assertThat;

import com.dailylife.support.IntegrationTest;
import com.dailylife.support.UserSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/** US-NOTE-01 (FR-NOTE-01..05, BR-15, TC-019). */
class NoteApiTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    UserSession me;

    @BeforeEach
    void setUp() throws Exception {
        me = UserSession.create(mvc, json);
    }

    private JsonNode create(Map<String, Object> body) throws Exception {
        MockHttpServletResponse res = me.post("/api/v1/notes", body);
        assertThat(res.getStatus()).as(res.getContentAsString()).isEqualTo(201);
        return me.read(res);
    }

    @Test
    @DisplayName("Create, edit and delete a note")
    void crud() throws Exception {
        String id = create(Map.of("title", "Important information", "content", "Wi-Fi code 1234")).get("id").asText();
        JsonNode edited = me.read(me.patch("/api/v1/notes/" + id, Map.of("content", "Wi-Fi code 5678")));
        assertThat(edited.get("title").asText()).isEqualTo("Important information");
        assertThat(edited.get("content").asText()).isEqualTo("Wi-Fi code 5678");
        assertThat(me.delete("/api/v1/notes/" + id).getStatus()).isEqualTo(204);
        assertThat(me.get("/api/v1/notes/" + id).getStatus()).isEqualTo(404);
    }

    @Test
    @DisplayName("A note with neither title nor content is rejected")
    void emptyNote() throws Exception {
        assertThat(me.post("/api/v1/notes", Map.of("title", "  ", "content", "")).getStatus()).isEqualTo(422);
    }

    @Test
    @DisplayName("TC-019 search finds words in the content; pinned notes come first")
    void searchPinnedFirst() throws Exception {
        create(Map.of("title", "Project ideas", "content", "Build a budgeting app"));
        create(Map.of("title", "App store checklist", "content", "Screenshots", "pinned", true));
        create(Map.of("title", "Groceries", "content", "Milk, bread"));

        JsonNode found = me.read(me.get("/api/v1/notes?q=app"));
        assertThat(found.get("totalItems").asInt()).isEqualTo(2);
        assertThat(found.get("items").get(0).get("pinned").asBoolean()).isTrue();
        assertThat(me.read(me.get("/api/v1/notes?q=budgeting")).get("items").get(0).get("title").asText())
                .isEqualTo("Project ideas");
    }

    @Test
    @DisplayName("FR-NOTE-05 pin and unpin; the pinned filter lists only pinned notes")
    void pin() throws Exception {
        String id = create(Map.of("title", "Landlord contact")).get("id").asText();
        create(Map.of("title", "Other"));
        assertThat(me.read(me.patch("/api/v1/notes/" + id + "/pin", Map.of("pinned", true))).get("pinned").asBoolean())
                .isTrue();
        JsonNode pinned = me.read(me.get("/api/v1/notes?pinned=true"));
        assertThat(pinned.get("totalItems").asInt()).isEqualTo(1);
        assertThat(me.read(me.get("/api/v1/notes")).get("items").get(0).get("id").asText()).isEqualTo(id);
    }

    @Test
    @DisplayName("TC-SEC-01 notes remain private to their owner")
    void privateNotes() throws Exception {
        String id = create(Map.of("title", "Diary")).get("id").asText();
        UserSession other = UserSession.create(mvc, json);
        assertThat(other.get("/api/v1/notes/" + id).getStatus()).isEqualTo(404);
        assertThat(other.patch("/api/v1/notes/" + id, Map.of("title", "x")).getStatus()).isEqualTo(404);
        assertThat(other.delete("/api/v1/notes/" + id).getStatus()).isEqualTo(404);
        assertThat(other.read(other.get("/api/v1/notes?q=diary")).get("totalItems").asInt()).isZero();
    }
}
