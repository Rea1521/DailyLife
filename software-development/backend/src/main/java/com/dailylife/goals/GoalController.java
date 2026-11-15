package com.dailylife.goals;

import com.dailylife.goals.dto.GoalRequest;
import com.dailylife.goals.dto.GoalResponse;
import com.dailylife.goals.dto.GoalTaskRequest;
import com.dailylife.goals.dto.MilestoneRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/goals")
public class GoalController {

    private final GoalService goals;

    public GoalController(GoalService goals) {
        this.goals = goals;
    }

    @GetMapping
    public List<GoalResponse> list(@AuthenticationPrincipal UUID userId,
                                   @RequestParam(required = false) String status) {
        return goals.list(userId, status);
    }

    @PostMapping
    public ResponseEntity<GoalResponse> create(@AuthenticationPrincipal UUID userId,
                                               @Valid @RequestBody GoalRequest req) {
        GoalResponse g = goals.create(userId, req);
        return ResponseEntity.created(URI.create("/api/v1/goals/" + g.id())).body(g);
    }

    @GetMapping("/{id}")
    public GoalResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return goals.get(userId, id);
    }

    @PatchMapping("/{id}")
    public GoalResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                               @Valid @RequestBody GoalRequest req) {
        return goals.update(userId, id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        goals.delete(userId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/milestones")
    public GoalResponse addMilestone(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                     @Valid @RequestBody MilestoneRequest req) {
        return goals.addMilestone(userId, id, req);
    }

    @PatchMapping("/{id}/milestones/{milestoneId}")
    public GoalResponse updateMilestone(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                        @PathVariable UUID milestoneId, @Valid @RequestBody MilestoneRequest req) {
        return goals.updateMilestone(userId, id, milestoneId, req);
    }

    @DeleteMapping("/{id}/milestones/{milestoneId}")
    public GoalResponse deleteMilestone(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                        @PathVariable UUID milestoneId) {
        return goals.deleteMilestone(userId, id, milestoneId);
    }

    @PostMapping("/{id}/tasks")
    public GoalResponse addTask(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                @Valid @RequestBody GoalTaskRequest req) {
        return goals.addTask(userId, id, req);
    }

    @PutMapping("/{id}/tasks/{taskId}")
    public GoalResponse linkTask(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                 @PathVariable UUID taskId) {
        return goals.linkTask(userId, id, taskId);
    }

    @DeleteMapping("/{id}/tasks/{taskId}")
    public GoalResponse unlinkTask(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                   @PathVariable UUID taskId) {
        return goals.unlinkTask(userId, id, taskId);
    }
}
