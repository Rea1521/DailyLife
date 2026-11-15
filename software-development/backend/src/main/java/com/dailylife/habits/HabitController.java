package com.dailylife.habits;

import com.dailylife.habits.dto.HabitRequest;
import com.dailylife.habits.dto.HabitResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/habits")
public class HabitController {

    private final HabitService habits;

    public HabitController(HabitService habits) {
        this.habits = habits;
    }

    @GetMapping
    public List<HabitResponse> list(@AuthenticationPrincipal UUID userId,
                                    @RequestParam(defaultValue = "false") boolean archived) {
        return habits.list(userId, archived);
    }

    @PostMapping
    public ResponseEntity<HabitResponse> create(@AuthenticationPrincipal UUID userId,
                                                @Valid @RequestBody HabitRequest req) {
        HabitResponse h = habits.create(userId, req);
        return ResponseEntity.created(URI.create("/api/v1/habits/" + h.id())).body(h);
    }

    @PatchMapping("/{id}")
    public HabitResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                @Valid @RequestBody HabitRequest req) {
        return habits.update(userId, id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        habits.delete(userId, id);
        return ResponseEntity.noContent().build();
    }

    /** Check in for a day (yyyy-MM-dd). Idempotent. */
    @PutMapping("/{id}/logs/{date}")
    public HabitResponse check(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                               @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return habits.check(userId, id, date, true);
    }

    @DeleteMapping("/{id}/logs/{date}")
    public HabitResponse uncheck(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                 @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return habits.check(userId, id, date, false);
    }
}
