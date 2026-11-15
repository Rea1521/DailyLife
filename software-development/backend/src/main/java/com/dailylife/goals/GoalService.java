package com.dailylife.goals;

import com.dailylife.common.error.ApiException;
import com.dailylife.goals.dto.GoalRequest;
import com.dailylife.goals.dto.GoalResponse;
import com.dailylife.goals.dto.GoalTaskRequest;
import com.dailylife.goals.dto.MilestoneRequest;
import com.dailylife.goals.dto.MilestoneResponse;
import com.dailylife.tasks.TaskService;
import com.dailylife.tasks.dto.CreateTaskRequest;
import com.dailylife.tasks.dto.TaskResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public API of the goals module (FR-GOAL): goals with a target date, milestones, linked tasks and progress. */
@Service
public class GoalService {

    private final GoalRepository goals;
    private final MilestoneRepository milestones;
    private final TaskService tasks;
    private final Clock clock;

    public GoalService(GoalRepository goals, MilestoneRepository milestones, TaskService tasks, Clock clock) {
        this.goals = goals;
        this.milestones = milestones;
        this.tasks = tasks;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> list(UUID userId, String status) {
        List<Goal> found = status == null || status.isBlank()
                ? goals.findByUserIdOrderByCreatedAtAsc(userId)
                : goals.findByUserIdAndStatusOrderByCreatedAtAsc(userId, status.toUpperCase());
        return found.stream().map(g -> toResponse(userId, g)).toList();
    }

    @Transactional(readOnly = true)
    public GoalResponse get(UUID userId, UUID id) {
        return toResponse(userId, load(userId, id));
    }

    @Transactional
    public GoalResponse create(UUID userId, GoalRequest req) {
        if (req.title() == null) {
            throw ApiException.validation("title", "Title is required.");
        }
        Goal g = new Goal(userId, req.title().trim(), req.description(), req.targetDate(), clock.instant());
        goals.save(g);
        return toResponse(userId, g);
    }

    @Transactional
    public GoalResponse update(UUID userId, UUID id, GoalRequest req) {
        Instant now = clock.instant();
        Goal g = load(userId, id);
        if (req.title() != null) g.setTitle(req.title().trim(), now);
        if (req.description() != null) g.setDescription(req.description(), now);
        if (Boolean.TRUE.equals(req.clearTargetDate())) {
            g.setTargetDate(null, now);
        } else if (req.targetDate() != null) {
            g.setTargetDate(req.targetDate(), now);
        }
        if (req.status() != null) g.setStatus(req.status(), now);
        return toResponse(userId, g);
    }

    /** Linked tasks stay; they only lose the link (ON DELETE SET NULL). */
    @Transactional
    public void delete(UUID userId, UUID id) {
        goals.delete(load(userId, id));
    }

    // ---------------------------------------------------------------- milestones

    @Transactional
    public GoalResponse addMilestone(UUID userId, UUID goalId, MilestoneRequest req) {
        Goal g = load(userId, goalId);
        if (req.title() == null) {
            throw ApiException.validation("title", "Title is required.");
        }
        Instant now = clock.instant();
        Milestone m = new Milestone(g.getId(), req.title().trim(), now);
        if (Boolean.TRUE.equals(req.done())) m.setDone(true, now);
        milestones.saveAndFlush(m);
        return toResponse(userId, g);
    }

    @Transactional
    public GoalResponse updateMilestone(UUID userId, UUID goalId, UUID milestoneId, MilestoneRequest req) {
        Goal g = load(userId, goalId);
        Milestone m = loadMilestone(g, milestoneId);
        if (req.title() != null) m.setTitle(req.title().trim());
        if (req.done() != null) m.setDone(req.done(), clock.instant());
        milestones.saveAndFlush(m);
        return toResponse(userId, g);
    }

    @Transactional
    public GoalResponse deleteMilestone(UUID userId, UUID goalId, UUID milestoneId) {
        Goal g = load(userId, goalId);
        milestones.delete(loadMilestone(g, milestoneId));
        milestones.flush();
        return toResponse(userId, g);
    }

    // ---------------------------------------------------------------- linked tasks

    @Transactional
    public GoalResponse linkTask(UUID userId, UUID goalId, UUID taskId) {
        Goal g = load(userId, goalId);
        tasks.setGoal(userId, taskId, g.getId());
        return toResponse(userId, g);
    }

    @Transactional
    public GoalResponse unlinkTask(UUID userId, UUID goalId, UUID taskId) {
        Goal g = load(userId, goalId);
        TaskResponse t = tasks.get(userId, taskId);
        if (g.getId().equals(t.goalId())) tasks.setGoal(userId, taskId, null);
        return toResponse(userId, g);
    }

    @Transactional
    public GoalResponse addTask(UUID userId, UUID goalId, GoalTaskRequest req) {
        Goal g = load(userId, goalId);
        TaskResponse t = tasks.create(userId,
                new CreateTaskRequest(req.title(), null, null, null, req.dueAt(), null, null, null, null));
        tasks.setGoal(userId, t.id(), g.getId());
        return toResponse(userId, g);
    }

    // ---------------------------------------------------------------- internals

    private Goal load(UUID userId, UUID id) {
        return goals.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Goal"));
    }

    private Milestone loadMilestone(Goal g, UUID milestoneId) {
        return milestones.findByIdAndGoalId(milestoneId, g.getId())
                .orElseThrow(() -> ApiException.notFound("Milestone"));
    }

    private GoalResponse toResponse(UUID userId, Goal g) {
        List<MilestoneResponse> ms = milestones.findByGoalIdOrderByCreatedAtAsc(g.getId()).stream()
                .map(m -> new MilestoneResponse(m.getId(), m.getTitle(), m.isDone(), m.getDoneAt())).toList();
        // Cancelled tasks do not count for or against the goal.
        List<TaskResponse> linked = tasks.forGoal(userId, g.getId()).stream()
                .filter(t -> !"CANCELLED".equals(t.status())).toList();
        int total = ms.size() + linked.size();
        int done = (int) ms.stream().filter(MilestoneResponse::done).count()
                + (int) linked.stream().filter(t -> "COMPLETED".equals(t.status())).count();
        int progress = total == 0 ? 0 : Math.round(done * 100f / total);
        return new GoalResponse(g.getId(), g.getTitle(), g.getDescription(), g.getTargetDate(), g.getStatus(),
                progress, done, total, ms, linked, g.getCreatedAt(), g.getUpdatedAt());
    }
}
