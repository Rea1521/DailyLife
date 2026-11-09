package com.dailylife.calendar;

import com.dailylife.calendar.dto.EventRequest;
import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.common.error.ApiException;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.user.UserService;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EventController {

    private final EventService events;
    private final UserService users;

    public EventController(EventService events, UserService users) {
        this.events = events;
        this.users = users;
    }

    /**
     * Events and occurrences in a window. {@code from}/{@code to} are dates (in the user's timezone; {@code to}
     * is exclusive) or ISO date-times.
     */
    @GetMapping("/api/v1/events")
    public List<EventResponse> list(@AuthenticationPrincipal UUID userId,
                                    @RequestParam String from, @RequestParam String to) {
        ZoneId zone = users.zoneOf(userId);
        return events.between(userId, parseBound(from, zone, "from"), parseBound(to, zone, "to"));
    }

    @PostMapping("/api/v1/events")
    public ResponseEntity<EventResponse> create(@AuthenticationPrincipal UUID userId,
                                                @Valid @RequestBody EventRequest req) {
        EventResponse e = events.create(userId, req);
        return ResponseEntity.created(URI.create("/api/v1/events/" + e.id())).body(e);
    }

    @GetMapping("/api/v1/events/{id}")
    public EventResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return events.get(userId, id);
    }

    @PatchMapping("/api/v1/events/{id}")
    public EventResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                @Valid @RequestBody EventRequest req,
                                @RequestParam(defaultValue = "all") String scope,
                                @RequestParam(required = false) String occurrence) {
        return events.update(userId, id, req, scope(scope), parseInstant(occurrence));
    }

    @DeleteMapping("/api/v1/events/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                       @RequestParam(defaultValue = "all") String scope,
                                       @RequestParam(required = false) String occurrence) {
        events.delete(userId, id, scope(scope), parseInstant(occurrence));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/events/{id}/tasks")
    public List<TaskResponse> linkedTasks(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return events.linkedTasks(userId, id);
    }

    @PutMapping("/api/v1/events/{id}/tasks/{taskId}")
    public ResponseEntity<Void> link(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                     @PathVariable UUID taskId) {
        events.link(userId, id, taskId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/events/{id}/tasks/{taskId}")
    public ResponseEntity<Void> unlink(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                       @PathVariable UUID taskId) {
        events.unlink(userId, id, taskId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/tasks/{taskId}/events")
    public List<EventResponse> eventsForTask(@AuthenticationPrincipal UUID userId, @PathVariable UUID taskId) {
        return events.forTask(userId, taskId);
    }

    private static EventService.Scope scope(String s) {
        return switch (s.toLowerCase(Locale.ROOT)) {
            case "this" -> EventService.Scope.THIS;
            case "all" -> EventService.Scope.ALL;
            default -> throw ApiException.validation("scope", "Scope must be 'this' or 'all'.");
        };
    }

    private static Instant parseInstant(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException e) {
            try {
                return Instant.parse(value);
            } catch (DateTimeParseException e2) {
                throw ApiException.validation("occurrence", "Use an ISO date-time such as 2026-11-09T07:00:00Z.");
            }
        }
    }

    private static Instant parseBound(String value, ZoneId zone, String field) {
        try {
            if (value.length() == 10) return LocalDate.parse(value).atStartOfDay(zone).toInstant();
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException e) {
            throw ApiException.validation(field, "Use a date (2026-11-08) or an ISO date-time.");
        }
    }
}
