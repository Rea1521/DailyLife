package com.dailylife.notifications;

import com.dailylife.common.web.PageResponse;
import com.dailylife.notifications.dto.CreateReminderRequest;
import com.dailylife.notifications.dto.NotificationResponse;
import com.dailylife.notifications.dto.ReminderResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    private final ReminderService reminders;
    private final NotificationService notifications;

    public NotificationController(ReminderService reminders, NotificationService notifications) {
        this.reminders = reminders;
        this.notifications = notifications;
    }

    // ------------------------------------------------------------ reminders

    @GetMapping("/api/v1/reminders")
    public List<ReminderResponse> reminders(@AuthenticationPrincipal UUID userId,
                                            @RequestParam(required = false) UUID taskId,
                                            @RequestParam(required = false) UUID eventId,
                                            @RequestParam(required = false) String status) {
        return reminders.list(userId, taskId, eventId, status);
    }

    @PostMapping("/api/v1/reminders")
    public ResponseEntity<ReminderResponse> createReminder(@AuthenticationPrincipal UUID userId,
                                                           @Valid @RequestBody CreateReminderRequest req) {
        ReminderResponse r = reminders.create(userId, req);
        return ResponseEntity.created(URI.create("/api/v1/reminders/" + r.id())).body(r);
    }

    @DeleteMapping("/api/v1/reminders/{id}")
    public ResponseEntity<Void> deleteReminder(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        reminders.delete(userId, id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------ in-app notifications

    @GetMapping("/api/v1/notifications")
    public PageResponse<NotificationResponse> inbox(@AuthenticationPrincipal UUID userId,
                                                    @RequestParam(defaultValue = "false") boolean unread,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return notifications.inbox(userId, unread, page, size);
    }

    @GetMapping("/api/v1/notifications/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal UUID userId) {
        return Map.of("unread", notifications.unreadCount(userId));
    }

    @PostMapping("/api/v1/notifications/{id}/read")
    public NotificationResponse read(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return notifications.markRead(userId, id);
    }

    @PostMapping("/api/v1/notifications/read-all")
    public Map<String, Integer> readAll(@AuthenticationPrincipal UUID userId) {
        return Map.of("marked", notifications.markAllRead(userId));
    }
}
