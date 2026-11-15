package com.dailylife.inbox;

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


/** FR-INBOX: capture now, sort later. */
class InboxApiTest extends IntegrationTest {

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
    @DisplayName("A captured line becomes a task, an event or a note and leaves the inbox")
    void captureAndConvert() throws Exception {
        String a = created("/api/v1/inbox", Map.of("text", "Renew driver's licence")).get("id").asText();
        String b = created("/api/v1/inbox", Map.of("text", "Coffee with Thandi")).get("id").asText();
        String c = created("/api/v1/inbox", Map.of("text", "Idea: budget tracker")).get("id").asText();
        assertThat(me.read(me.get("/api/v1/inbox"))).hasSize(3);

        JsonNode task = me.read(me.post("/api/v1/inbox/" + a + "/convert", Map.of("type", "TASK", "dueAt", inDays(3))));
        assertThat(task.get("convertedType").asText()).isEqualTo("TASK");
        assertThat(me.read(me.get("/api/v1/tasks/" + task.get("convertedId").asText())).get("title").asText())
                .isEqualTo("Renew driver's licence");

        assertThat(me.post("/api/v1/inbox/" + b + "/convert", Map.of("type", "EVENT")).getStatus()).isEqualTo(422);
        String start = inDays(1);
        JsonNode event = me.read(me.post("/api/v1/inbox/" + b + "/convert", Map.of("type", "EVENT", "startAt", start,
                "endAt", OffsetDateTime.parse(start).plusHours(1).toString())));
        assertThat(me.read(me.get("/api/v1/events/" + event.get("convertedId").asText())).get("title").asText())
                .isEqualTo("Coffee with Thandi");

        JsonNode note = me.read(me.post("/api/v1/inbox/" + c + "/convert", Map.of("type", "NOTE")));
        assertThat(me.read(me.get("/api/v1/notes/" + note.get("convertedId").asText())).get("content").asText())
                .isEqualTo("Idea: budget tracker");

        assertThat(me.read(me.get("/api/v1/inbox"))).isEmpty();
        assertThat(me.post("/api/v1/inbox/" + a + "/convert", Map.of("type", "NOTE")).getStatus()).isEqualTo(409);
    }

    @Test
    @DisplayName("Editing, deleting, validation and other users' items")
    void editDeleteIsolation() throws Exception {
        String id = created("/api/v1/inbox", Map.of("text", "Cal mom")).get("id").asText();
        assertThat(me.read(me.patch("/api/v1/inbox/" + id, Map.of("text", "Call mom"))).get("text").asText())
                .isEqualTo("Call mom");
        assertThat(me.post("/api/v1/inbox", Map.of("text", "   ")).getStatus()).isEqualTo(422);
        assertThat(me.post("/api/v1/inbox/" + id + "/convert", Map.of("type", "HABIT")).getStatus()).isEqualTo(422);

        UserSession other = UserSession.create(mvc, json);
        assertThat(other.post("/api/v1/inbox/" + id + "/convert", Map.of("type", "TASK")).getStatus()).isEqualTo(404);
        assertThat(other.read(other.get("/api/v1/inbox"))).isEmpty();
        assertThat(me.delete("/api/v1/inbox/" + id).getStatus()).isEqualTo(204);
        assertThat(me.read(me.get("/api/v1/inbox"))).isEmpty();
    }
}
