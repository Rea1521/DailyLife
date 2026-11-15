package com.dailylife.tasks;

import com.dailylife.common.error.ApiException;
import com.dailylife.common.recurrence.InvalidRecurrenceException;
import com.dailylife.common.recurrence.RecurrenceRule;
import com.dailylife.common.web.PageResponse;
import com.dailylife.tasks.dto.CategoryRequest;
import com.dailylife.tasks.dto.CategoryResponse;
import com.dailylife.tasks.dto.CompleteTaskResponse;
import com.dailylife.tasks.dto.CreateTaskRequest;
import com.dailylife.tasks.dto.TaskFilter;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.tasks.dto.UpdateTaskRequest;
import com.dailylife.user.UserService;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public API of the tasks module (FR-TASK-01..12, BR-02..BR-05, BR-14). */
@Service
public class TaskService {

    public enum DeleteScope { OCCURRENCE, SERIES }

    private static final int MAX_PAGE_SIZE = 100;
    private static final Map<String, String> SORT_FIELDS =
            Map.of("dueAt", "dueAt", "priority", "priorityRank", "createdAt", "createdAt", "title", "title");

    private final TaskRepository tasks;
    private final TaskCategoryRepository categories;
    private final UserService users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public TaskService(TaskRepository tasks, TaskCategoryRepository categories, UserService users,
                       ApplicationEventPublisher events, Clock clock) {
        this.tasks = tasks;
        this.categories = categories;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- categories

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories(UUID userId) {
        return categories.findByUserIdOrderByNameAsc(userId).stream().map(TaskService::toResponse).toList();
    }

    @Transactional
    public CategoryResponse createCategory(UUID userId, CategoryRequest req) {
        if (req.name() == null || req.name().isBlank()) {
            throw ApiException.validation("name", "Name is required.");
        }
        String name = req.name().trim();
        ensureCategoryNameFree(userId, name, null);
        TaskCategory c = categories.save(new TaskCategory(userId, name, req.color(), clock.instant()));
        return toResponse(c);
    }

    @Transactional
    public CategoryResponse updateCategory(UUID userId, UUID id, CategoryRequest req) {
        TaskCategory c = loadCategory(userId, id);
        if (req.name() != null) {
            String name = req.name().trim();
            if (name.isEmpty()) throw ApiException.validation("name", "Name is required.");
            ensureCategoryNameFree(userId, name, id);
            c.rename(name);
        }
        if (req.color() != null) c.recolour(req.color());
        return toResponse(c);
    }

    /** BR-14: tasks in the category become uncategorised (ON DELETE SET NULL). */
    @Transactional
    public void deleteCategory(UUID userId, UUID id) {
        categories.delete(loadCategory(userId, id));
    }

    // ---------------------------------------------------------------- queries

    @Transactional(readOnly = true)
    public PageResponse<TaskResponse> list(UUID userId, TaskFilter f, int page, int size, String sort) {
        Instant now = clock.instant();
        List<UUID> searchIds = null;
        if (f.q() != null && !f.q().isBlank()) {
            searchIds = tasks.searchIds(userId, f.q().trim());
            if (searchIds.isEmpty()) {
                return new PageResponse<>(List.of(), page, size, 0);
            }
        }
        List<TaskStatus> statuses = parseEnumList(f.status(), TaskStatus.class, "status");
        List<TaskPriority> priorities = parseEnumList(f.priority(), TaskPriority.class, "priority");
        final List<UUID> ids = searchIds;

        Specification<Task> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("userId"), userId));
            p.add(f.parentId() == null ? cb.isNull(root.get("parentTaskId"))
                    : cb.equal(root.get("parentTaskId"), f.parentId()));
            if (!statuses.isEmpty()) p.add(root.get("status").in(statuses));
            if (!priorities.isEmpty()) p.add(root.get("priority").in(priorities));
            if (f.categoryId() != null) p.add(cb.equal(root.get("categoryId"), f.categoryId()));
            if (f.dueFrom() != null) p.add(cb.greaterThanOrEqualTo(root.get("dueAt"), f.dueFrom().toInstant()));
            if (f.dueTo() != null) p.add(cb.lessThan(root.get("dueAt"), f.dueTo().toInstant()));
            if (Boolean.TRUE.equals(f.overdue())) {
                p.add(cb.lessThan(root.get("dueAt"), now));
                p.add(root.get("status").in(TaskStatus.TODO, TaskStatus.IN_PROGRESS));
            }
            if (ids != null) p.add(root.get("id").in(ids));
            return cb.and(p.toArray(Predicate[]::new));
        };
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<Task> result = tasks.findAll(spec, PageRequest.of(Math.max(page, 0), safeSize, parseSort(sort)));
        return PageResponse.of(result, t -> toResponse(t, now, null));
    }

    @Transactional(readOnly = true)
    public TaskResponse get(UUID userId, UUID id) {
        Task t = load(userId, id);
        return withSubtasks(t, clock.instant());
    }

    /** Top-level tasks due in [from, to); used by the calendar views (FR-CAL-08). */
    @Transactional(readOnly = true)
    public List<TaskResponse> dueBetween(UUID userId, Instant from, Instant to) {
        Instant now = clock.instant();
        return tasks.findDueBetween(userId, from, to).stream().map(t -> toResponse(t, now, null)).toList();
    }

    /** Every task, subtask and category of the user, for the data export (FR-AUTH-09). */
    @Transactional(readOnly = true)
    public Map<String, Object> exportAll(UUID userId) {
        Instant now = clock.instant();
        List<TaskResponse> all = tasks.findAll((root, q, cb) -> cb.equal(root.get("userId"), userId),
                Sort.by("createdAt")).stream().map(t -> toResponse(t, now, null)).toList();
        return Map.of("taskCategories", listCategories(userId), "tasks", all);
    }

    /** True if the task exists and belongs to the user (used by the calendar to link tasks). */
    @Transactional(readOnly = true)
    public boolean exists(UUID userId, UUID taskId) {
        return tasks.findByIdAndUserId(taskId, userId).isPresent();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getMany(UUID userId, java.util.Collection<UUID> ids) {
        Instant now = clock.instant();
        if (ids.isEmpty()) return List.of();
        return tasks.findAllById(ids).stream().filter(t -> t.getUserId().equals(userId))
                .map(t -> toResponse(t, now, null)).toList();
    }

    @Transactional(readOnly = true)
    public TaskDay day(UUID userId, Instant dayStart, Instant dayEnd) {
        Instant now = clock.instant();
        List<Task> due = tasks.findDueBetween(userId, dayStart, dayEnd);
        List<Task> overdue = tasks.findOverdue(userId, dayStart);
        int completed = (int) due.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        return new TaskDay(
                due.stream().map(t -> toResponse(t, now, null)).toList(),
                overdue.stream().limit(20).map(t -> toResponse(t, now, null)).toList(),
                due.size(), completed, overdue.size());
    }

    /** Open top-level tasks that were due before {@code before} (weekly review, planner). */
    @Transactional(readOnly = true)
    public List<TaskResponse> overdue(UUID userId, Instant before, int limit) {
        Instant now = clock.instant();
        return tasks.findOverdue(userId, before).stream().limit(limit).map(t -> toResponse(t, now, null)).toList();
    }

    /** Top-level tasks completed in [from, to) (weekly review). */
    @Transactional(readOnly = true)
    public List<TaskResponse> completedBetween(UUID userId, Instant from, Instant to) {
        Instant now = clock.instant();
        return tasks.findCompletedBetween(userId, from, to).stream().map(t -> toResponse(t, now, null)).toList();
    }

    /** Tasks linked to a goal (FR-GOAL); the goals module checks that the goal belongs to the user. */
    @Transactional(readOnly = true)
    public List<TaskResponse> forGoal(UUID userId, UUID goalId) {
        Instant now = clock.instant();
        return tasks.findByGoalIdAndUserIdOrderByCreatedAtAsc(goalId, userId).stream()
                .map(t -> toResponse(t, now, null)).toList();
    }

    /** Links a task to a goal, or removes the link when {@code goalId} is null. */
    @Transactional
    public TaskResponse setGoal(UUID userId, UUID taskId, UUID goalId) {
        Instant now = clock.instant();
        Task t = load(userId, taskId);
        t.setGoalId(goalId, now);
        return toResponse(t, now, null);
    }

    // ---------------------------------------------------------------- commands

    @Transactional
    public TaskResponse create(UUID userId, CreateTaskRequest req) {
        Instant now = clock.instant();
        Task t = new Task(userId, req.title().trim(), now);
        t.setDescription(req.description(), now);
        if (req.priority() != null) t.setPriority(TaskPriority.valueOf(req.priority()), now);
        if (req.status() != null) t.setStatusOpen(TaskStatus.valueOf(req.status()), now);
        if (req.dueAt() != null) t.setDueAt(req.dueAt().toInstant(), now);
        if (req.categoryId() != null) t.setCategoryId(loadCategory(userId, req.categoryId()).getId(), now);
        if (req.estimatedMinutes() != null) t.setEstimatedMinutes(req.estimatedMinutes(), now);
        if (req.parentTaskId() != null) {
            attachToParent(userId, t, req.parentTaskId());
        }
        if (req.rrule() != null && !req.rrule().isBlank()) {
            startSeries(userId, t, req.rrule());
        }
        tasks.save(t);
        return toResponse(t, now, null);
    }

    @Transactional
    public TaskResponse createSubtask(UUID userId, UUID parentId, CreateTaskRequest req) {
        CreateTaskRequest sub = new CreateTaskRequest(req.title(), req.description(), req.priority(), req.status(),
                req.dueAt(), req.categoryId(), parentId, req.rrule(), req.estimatedMinutes());
        return create(userId, sub);
    }

    @Transactional
    public TaskResponse update(UUID userId, UUID id, UpdateTaskRequest req) {
        Instant now = clock.instant();
        Task t = load(userId, id);
        if (req.title() != null) t.setTitle(req.title().trim(), now);
        if (req.description() != null) t.setDescription(req.description(), now);
        if (req.priority() != null) t.setPriority(TaskPriority.valueOf(req.priority()), now);
        if (req.estimatedMinutes() != null) t.setEstimatedMinutes(req.estimatedMinutes(), now);
        if (Boolean.TRUE.equals(req.clearCategory())) {
            t.setCategoryId(null, now);
        } else if (req.categoryId() != null) {
            t.setCategoryId(loadCategory(userId, req.categoryId()).getId(), now);
        }
        Instant oldDue = t.getDueAt();
        if (Boolean.TRUE.equals(req.clearDueAt())) {
            if (t.isRecurring() && !Boolean.TRUE.equals(req.clearRrule())) {
                throw ApiException.validation("dueAt", "A repeating task needs a due date. Stop the repeat first.");
            }
            t.setDueAt(null, now);
        } else if (req.dueAt() != null) {
            // For a repeating task this moves only this occurrence; the series keeps its anchor (SADS 8.3).
            t.setDueAt(req.dueAt().toInstant(), now);
        }
        if (!java.util.Objects.equals(oldDue, t.getDueAt())) {
            events.publishEvent(new TaskDueChangedEvent(userId, t.getId(), t.getDueAt()));
        }
        if (Boolean.TRUE.equals(req.clearRrule())) {
            if (t.isRecurring()) t.endSeries(now);
        } else if (req.rrule() != null && !req.rrule().isBlank() && !req.rrule().equals(t.getRrule())) {
            if (!t.getStatus().isOpen()) {
                throw ApiException.validation("rrule", "Only an open task can change its repeat rule.");
            }
            startSeries(userId, t, req.rrule());
        }
        if (req.status() != null) {
            TaskStatus status = TaskStatus.valueOf(req.status());
            if (status == TaskStatus.COMPLETED && t.getStatus() != TaskStatus.COMPLETED) {
                return complete(userId, id, false).task();
            } else if (status == TaskStatus.CANCELLED) {
                t.cancel(false, now);
            } else if (status.isOpen()) {
                t.setStatusOpen(status, now);
            }
        }
        return withSubtasks(t, now);
    }

    /** FR-TASK-05/06, BR-03, BR-05: completes the task and rolls a repeating series forward. */
    @Transactional
    public CompleteTaskResponse complete(UUID userId, UUID id, boolean force) {
        Instant now = clock.instant();
        Task t = load(userId, id);
        if (t.getStatus() == TaskStatus.COMPLETED) {
            return new CompleteTaskResponse(withSubtasks(t, now), null);
        }
        if (t.getStatus() == TaskStatus.CANCELLED) {
            throw ApiException.conflict("TASK_CANCELLED", "A cancelled task cannot be completed. Reopen it first.");
        }
        if (!force && !t.isSubtask()) {
            boolean inProgress = tasks.findByParentTaskIdAndUserIdOrderByCreatedAtAsc(t.getId(), userId).stream()
                    .anyMatch(s -> s.getStatus() == TaskStatus.IN_PROGRESS);
            if (inProgress) {
                throw ApiException.conflict("SUBTASKS_IN_PROGRESS",
                        "A subtask is still in progress. Confirm to complete the task anyway.");
            }
        }
        t.complete(now);
        Task next = rollSeries(userId, t, now);
        events.publishEvent(new TaskClosedEvent(userId, t.getId()));
        return new CompleteTaskResponse(withSubtasks(t, now), next == null ? null : withSubtasks(next, now));
    }

    @Transactional
    public TaskResponse reopen(UUID userId, UUID id) {
        Instant now = clock.instant();
        Task t = load(userId, id);
        if (t.getStatus().isOpen()) {
            return withSubtasks(t, now);
        }
        t.setStatusOpen(TaskStatus.TODO, now);
        return withSubtasks(t, now);
    }

    /** Skips this occurrence of a repeating task and creates the next one (SADS 8.3). */
    @Transactional
    public CompleteTaskResponse skip(UUID userId, UUID id) {
        Instant now = clock.instant();
        Task t = load(userId, id);
        if (!t.isRecurring()) {
            throw ApiException.validation("id", "Only a repeating task can be skipped.");
        }
        if (!t.getStatus().isOpen()) {
            throw ApiException.conflict("TASK_NOT_OPEN", "Only an open occurrence can be skipped.");
        }
        t.cancel(true, now);
        Task next = rollSeries(userId, t, now);
        events.publishEvent(new TaskClosedEvent(userId, t.getId()));
        return new CompleteTaskResponse(withSubtasks(t, now), next == null ? null : withSubtasks(next, now));
    }

    /** BR-04. For a repeating task, OCCURRENCE skips it (history kept) and SERIES removes the open occurrences. */
    @Transactional
    public void delete(UUID userId, UUID id, DeleteScope scope) {
        Task t = load(userId, id);
        if (t.isRecurring() && !t.isSubtask()) {
            if (scope == DeleteScope.SERIES) {
                List<Task> open = tasks.findBySeriesIdAndUserId(t.getSeriesId(), userId).stream()
                        .filter(s -> s.getStatus().isOpen()).toList();
                open.forEach(s -> events.publishEvent(new TaskClosedEvent(userId, s.getId())));
                tasks.deleteAll(open);
                if (!t.getStatus().isOpen()) t.endSeries(clock.instant());
                return;
            }
            if (t.getStatus().isOpen()) {
                skip(userId, id);
                return;
            }
        }
        events.publishEvent(new TaskClosedEvent(userId, t.getId()));
        tasks.delete(t);
    }

    // ---------------------------------------------------------------- internals

    /** BR-05: one open occurrence per series; the next is the first rule date after max(now, due). */
    private Task rollSeries(UUID userId, Task done, Instant now) {
        if (!done.isRecurring() || done.isSubtask()) return null;
        boolean otherOpen = tasks.findBySeriesIdAndUserId(done.getSeriesId(), userId).stream()
                .anyMatch(s -> !s.getId().equals(done.getId()) && s.getStatus().isOpen());
        if (otherOpen) return null;
        RecurrenceRule rule = parseRule(done.getRrule());
        if (rule.count().isPresent() && done.getOccurrenceIndex() >= rule.count().get()) return null;
        ZoneId zone = ZoneId.of(done.getTimezone());
        Instant after = done.getDueAt().isAfter(now) ? done.getDueAt() : now;
        var nextDue = rule.nextAfter(done.getSeriesStart().atZone(zone), after);
        if (nextDue.isEmpty()) return null;
        Task next = done.nextOccurrence(nextDue.get().toInstant(), now);
        tasks.save(next);
        for (Task sub : tasks.findByParentTaskIdAndUserIdOrderByCreatedAtAsc(done.getId(), userId)) {
            tasks.save(sub.copyAsSubtaskOf(next.getId(), now));
        }
        tasks.flush();
        events.publishEvent(new TaskRolledEvent(userId, done.getId(), next.getId(), next.getDueAt()));
        return next;
    }

    private void startSeries(UUID userId, Task t, String rrule) {
        if (t.isSubtask()) {
            throw ApiException.validation("rrule", "Subtasks cannot repeat. Make the parent task repeat instead.");
        }
        if (t.getDueAt() == null) {
            throw ApiException.validation("dueAt", "A repeating task needs a due date.");
        }
        parseRule(rrule);
        t.startSeries(rrule.trim().toUpperCase(Locale.ROOT), users.zoneOf(userId).getId(), clock.instant());
    }

    /** BR-02: one level of subtasks, same owner. */
    private void attachToParent(UUID userId, Task child, UUID parentId) {
        Task parent = tasks.findByIdAndUserId(parentId, userId)
                .orElseThrow(() -> ApiException.validation("parentTaskId", "Parent task not found."));
        if (parent.isSubtask()) {
            throw ApiException.validation("parentTaskId", "Subtasks can only be one level deep.");
        }
        child.setParentTaskId(parent.getId());
    }

    private static RecurrenceRule parseRule(String rrule) {
        try {
            return RecurrenceRule.parse(rrule);
        } catch (InvalidRecurrenceException e) {
            throw ApiException.validation("rrule", e.getMessage());
        }
    }

    private Task load(UUID userId, UUID id) {
        return tasks.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Task"));
    }

    private TaskCategory loadCategory(UUID userId, UUID id) {
        return categories.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Category"));
    }

    private void ensureCategoryNameFree(UUID userId, String name, UUID exceptId) {
        boolean taken = categories.findByName(userId, name).stream().anyMatch(c -> !c.getId().equals(exceptId));
        if (taken) {
            throw ApiException.conflict("CATEGORY_EXISTS", "You already have a category with this name.");
        }
    }

    private TaskResponse withSubtasks(Task t, Instant now) {
        List<TaskResponse> subs = t.isSubtask() ? null
                : tasks.findByParentTaskIdAndUserIdOrderByCreatedAtAsc(t.getId(), t.getUserId()).stream()
                        .map(s -> toResponse(s, now, null)).toList();
        return toResponse(t, now, subs);
    }

    private static TaskResponse toResponse(Task t, Instant now, List<TaskResponse> subtasks) {
        return new TaskResponse(t.getId(), t.getTitle(), t.getDescription(), t.getPriority().name(),
                t.getStatus().name(), t.getDueAt(), t.isOverdue(now), t.getCompletedAt(), t.getCategoryId(),
                t.getParentTaskId(), t.getRrule(), t.getSeriesId(), t.isSkipped() ? Boolean.TRUE : null, subtasks,
                t.getCreatedAt(), t.getUpdatedAt(), t.getGoalId(), t.getEstimatedMinutes());
    }

    private static CategoryResponse toResponse(TaskCategory c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getColor());
    }

    private static Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Order.asc("dueAt"), Sort.Order.asc("createdAt"));
        }
        String[] parts = sort.split(",");
        String field = SORT_FIELDS.get(parts[0].trim());
        if (field == null) {
            throw ApiException.validation("sort", "Sort by dueAt, priority, createdAt or title.");
        }
        boolean desc = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
        return Sort.by(desc ? Sort.Order.desc(field) : Sort.Order.asc(field), Sort.Order.asc("createdAt"));
    }

    private static <E extends Enum<E>> List<E> parseEnumList(String csv, Class<E> type, String field) {
        if (csv == null || csv.isBlank()) return List.of();
        try {
            return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                    .map(s -> Enum.valueOf(type, s.toUpperCase(Locale.ROOT))).collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            throw ApiException.validation(field, "Unknown " + field + " value.");
        }
    }

}
