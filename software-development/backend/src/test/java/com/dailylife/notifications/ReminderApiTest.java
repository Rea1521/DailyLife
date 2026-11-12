package com.dailylife.notifications;

import static org.assertj.core.api.Assertions.assertThat;

import com.dailylife.support.IntegrationTest;
import com.dailylife.support.MutableClock;
import com.dailylife.support.RecordingMailService;
import com.dailylife.support.UserSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** US-REM-01..04 (FR-REM-01..05, BR-10..13, TC-020..022, TC-R14). */
class ReminderApiTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MutableClock clock;
    @Autowired ReminderDispatcher dispatcher;
    @Autowired RecordingMailService mail;

    @AfterEach
    void resetClock() {
        clock.reset();
    }

    private static String inHours(long h) {
        return OffsetDateTime.now(ZoneOffset.UTC).plusHours(h).truncatedTo(ChronoUnit.MINUTES).toString();
    }

    private String task(UserSession me, String title, String dueAt, String rrule) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("title", title, "dueAt", dueAt));
        if (rrule != null) body.put("rrule", rrule);
        return me.read(me.post("/api/v1/tasks", body)).get("id").asText();
    }

    private JsonNode remindTask(UserSession me, String taskId, int offset) throws Exception {
        var res = me.post("/api/v1/reminders", Map.of("taskId", taskId, "offsetMinutes", offset));
        assertThat(res.getStatus()).isEqualTo(201);
        return me.read(res);
    }

    /** Moves time forward, runs the dispatcher like the timer would, then returns to real time for API calls. */
    private void runAt(Duration later) {
        clock.advance(later);
        try {
            dispatcher.dispatchBatch();
        } finally {
            clock.reset();
        }
    }

    private JsonNode reminders(UserSession me, String query) throws Exception {
        return me.read(me.get("/api/v1/reminders" + query));
    }

    private JsonNode inbox(UserSession me) throws Exception {
        return me.read(me.get("/api/v1/notifications")).get("items");
    }

    private String email(UserSession me) {
        return me.user.get("email").asText();
    }

    @Test
    @DisplayName("TC-020 a relative reminder is created at due minus offset and listed as PENDING")
    void createRelative() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String id = task(me, "Submit assignment", inHours(3), null);
        JsonNode r = remindTask(me, id, 60);
        assertThat(r.get("status").asText()).isEqualTo("PENDING");
        assertThat(r.get("title").asText()).isEqualTo("Submit assignment");
        assertThat(r.get("offsetMinutes").asInt()).isEqualTo(60);
        assertThat(reminders(me, "?taskId=" + id)).hasSize(1);
        assertThat(me.read(me.get("/api/v1/dashboard/today")).get("upcomingReminders")).hasSize(1);
    }

    @Test
    @DisplayName("Reminder times in the past, or with both offset and time, are rejected with 422")
    void rejectsInvalid() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String id = task(me, "Soon", inHours(1), null);
        var past = me.post("/api/v1/reminders", Map.of("taskId", id, "offsetMinutes", 120));
        assertThat(past.getStatus()).isEqualTo(422);
        var both = me.post("/api/v1/reminders", Map.of("taskId", id, "offsetMinutes", 10, "remindAt", inHours(0)));
        assertThat(both.getStatus()).isEqualTo(422);
        var neither = me.post("/api/v1/reminders", Map.of("offsetMinutes", 10));
        assertThat(neither.getStatus()).isEqualTo(422);
    }

    @Test
    @DisplayName("Due reminder: SENT, one in-app notification and one email; running again sends nothing more")
    void dispatchOnce() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String id = task(me, "Pay rent", inHours(2), null);
        remindTask(me, id, 60);
        long emailsBefore = mail.countTo(email(me), "Reminder:");

        runAt(Duration.ofMinutes(61));
        runAt(Duration.ofMinutes(62));

        assertThat(reminders(me, "?status=SENT&taskId=" + id)).hasSize(1);
        JsonNode items = inbox(me);
        assertThat(items).hasSize(1);
        assertThat(items.get(0).get("title").asText()).isEqualTo("Pay rent");
        assertThat(items.get(0).get("linkType").asText()).isEqualTo("TASK");
        assertThat(items.get(0).get("linkId").asText()).isEqualTo(id);
        assertThat(mail.countTo(email(me), "Reminder:")).isEqualTo(emailsBefore + 1);
        assertThat(me.read(me.get("/api/v1/notifications/unread-count")).get("unread").asLong()).isEqualTo(1);
    }

    @Test
    @DisplayName("Email turned off in settings: in-app only")
    void emailDisabled() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        me.patch("/api/v1/users/me/settings", Map.of("emailEnabled", false));
        String id = task(me, "Quiet", inHours(2), null);
        remindTask(me, id, 60);
        long before = mail.countTo(email(me), "Reminder:");
        runAt(Duration.ofMinutes(61));
        assertThat(inbox(me)).hasSize(1);
        assertThat(mail.countTo(email(me), "Reminder:")).isEqualTo(before);
    }

    @Test
    @DisplayName("TC-021 completing the task cancels its pending reminder")
    void completedTaskCancels() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String id = task(me, "Done early", inHours(3), null);
        remindTask(me, id, 30);
        me.post("/api/v1/tasks/" + id + "/complete", null);
        assertThat(reminders(me, "?taskId=" + id)).isEmpty();
        assertThat(reminders(me, "?status=CANCELLED&taskId=" + id)).hasSize(1);
        runAt(Duration.ofHours(3));
        assertThat(inbox(me)).isEmpty();
    }

    @Test
    @DisplayName("TC-022 a reminder that could not go out within 15 minutes is MISSED and shown in-app only")
    void missed() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String id = task(me, "Call home", inHours(2), null);
        remindTask(me, id, 60);
        long before = mail.countTo(email(me), "Reminder:");
        runAt(Duration.ofMinutes(60 + 20));
        assertThat(reminders(me, "?status=MISSED")).hasSize(1);
        assertThat(inbox(me).get(0).get("title").asText()).isEqualTo("Missed: Call home");
        assertThat(mail.countTo(email(me), "Reminder:")).isEqualTo(before);
    }

    @Test
    @DisplayName("TC-R14 skipping a repeating task moves its reminder to the next occurrence")
    void skipMovesReminder() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String id = task(me, "Gym", inHours(24), "FREQ=DAILY");
        JsonNode before = remindTask(me, id, 60);
        JsonNode skipped = me.read(me.post("/api/v1/tasks/" + id + "/skip", null));
        String nextId = skipped.get("nextOccurrence").get("id").asText();

        JsonNode pending = reminders(me, "");
        assertThat(pending).hasSize(1);
        assertThat(pending.get(0).get("id").asText()).isEqualTo(before.get("id").asText());
        assertThat(pending.get(0).get("taskId").asText()).isEqualTo(nextId);
        Instant oldAt = Instant.parse(before.get("remindAt").asText());
        assertThat(Instant.parse(pending.get(0).get("remindAt").asText())).isAfter(oldAt);
    }

    @Test
    @DisplayName("A relative reminder on a weekly event re-arms for next week after it is sent")
    void weeklyEventRearms() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String start = inHours(2);
        String end = OffsetDateTime.parse(start).plusHours(1).toString();
        String eventId = me.read(me.post("/api/v1/events", Map.of("title", "Lecture", "startAt", start,
                "endAt", end, "rrule", "FREQ=WEEKLY"))).get("id").asText();
        var created = me.post("/api/v1/reminders", Map.of("eventId", eventId, "offsetMinutes", 30));
        assertThat(created.getStatus()).isEqualTo(201);
        Instant first = Instant.parse(me.read(created).get("remindAt").asText());

        runAt(Duration.ofMinutes(91));

        JsonNode pending = reminders(me, "?eventId=" + eventId);
        assertThat(pending).hasSize(1);
        assertThat(Instant.parse(pending.get(0).get("remindAt").asText())).isEqualTo(first.plus(Duration.ofDays(7)));
        assertThat(inbox(me).get(0).get("linkType").asText()).isEqualTo("EVENT");
    }

    @Test
    @DisplayName("BR-12 an email failure is retried with backoff; the in-app notice is not duplicated")
    void emailRetry() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String id = task(me, "Retry me", inHours(2), null);
        remindTask(me, id, 60);
        long before = mail.countTo(email(me), "Reminder:");

        mail.failNext();
        runAt(Duration.ofMinutes(61));
        assertThat(reminders(me, "?taskId=" + id)).hasSize(1);       // still PENDING
        assertThat(mail.countTo(email(me), "Reminder:")).isEqualTo(before);

        runAt(Duration.ofMinutes(61).plusSeconds(10));               // before the 30 s backoff: nothing
        assertThat(mail.countTo(email(me), "Reminder:")).isEqualTo(before);

        runAt(Duration.ofMinutes(62));                               // after the backoff
        assertThat(reminders(me, "?status=SENT&taskId=" + id)).hasSize(1);
        assertThat(mail.countTo(email(me), "Reminder:")).isEqualTo(before + 1);
        assertThat(inbox(me)).hasSize(1);
    }

    @Test
    @DisplayName("FR-REM-04 notifications can be marked read one at a time or all at once")
    void readAndReadAll() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        remindTask(me, task(me, "One", inHours(2), null), 60);
        remindTask(me, task(me, "Two", inHours(2), null), 60);
        runAt(Duration.ofMinutes(61));
        JsonNode items = inbox(me);
        assertThat(items).hasSize(2);

        var read = me.post("/api/v1/notifications/" + items.get(0).get("id").asText() + "/read", null);
        assertThat(me.read(read).get("read").asBoolean()).isTrue();
        assertThat(me.read(me.get("/api/v1/notifications?unread=true")).get("items")).hasSize(1);

        assertThat(me.read(me.post("/api/v1/notifications/read-all", null)).get("marked").asInt()).isEqualTo(1);
        assertThat(me.read(me.get("/api/v1/notifications/unread-count")).get("unread").asLong()).isZero();
    }

    @Test
    @DisplayName("TC-SEC-03 another user's reminders and notifications are invisible (404)")
    void isolation() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        UserSession other = UserSession.create(mvc, json);
        String id = task(me, "Private", inHours(2), null);
        String reminderId = remindTask(me, id, 60).get("id").asText();
        runAt(Duration.ofMinutes(61));
        String notificationId = inbox(me).get(0).get("id").asText();

        assertThat(other.post("/api/v1/reminders", Map.of("taskId", id, "offsetMinutes", 10)).getStatus())
                .isEqualTo(404);
        assertThat(other.delete("/api/v1/reminders/" + reminderId).getStatus()).isEqualTo(404);
        assertThat(other.post("/api/v1/notifications/" + notificationId + "/read", null).getStatus()).isEqualTo(404);
        assertThat(reminders(other, "?status=SENT")).isEmpty();
        assertThat(inbox(other)).isEmpty();
    }

    @Test
    @DisplayName("Deleting a reminder removes it")
    void deleteReminder() throws Exception {
        UserSession me = UserSession.create(mvc, json);
        String reminderId = remindTask(me, task(me, "Maybe", inHours(5), null), 60).get("id").asText();
        assertThat(me.delete("/api/v1/reminders/" + reminderId).getStatus()).isEqualTo(204);
        assertThat(reminders(me, "")).isEmpty();
    }
}
