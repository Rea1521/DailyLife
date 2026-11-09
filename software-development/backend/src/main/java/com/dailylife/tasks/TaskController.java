package com.dailylife.tasks;

import com.dailylife.common.web.PageResponse;
import com.dailylife.tasks.dto.CategoryRequest;
import com.dailylife.tasks.dto.CategoryResponse;
import com.dailylife.tasks.dto.CompleteTaskResponse;
import com.dailylife.tasks.dto.CreateTaskRequest;
import com.dailylife.tasks.dto.TaskFilter;
import com.dailylife.tasks.dto.TaskResponse;
import com.dailylife.tasks.dto.UpdateTaskRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TaskController {

    private final TaskService tasks;

    public TaskController(TaskService tasks) {
        this.tasks = tasks;
    }

    @GetMapping("/api/v1/tasks")
    public PageResponse<TaskResponse> list(
            @AuthenticationPrincipal UUID userId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dueFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dueTo,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID parentId,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        TaskFilter filter = new TaskFilter(status, priority, categoryId, dueFrom, dueTo, q, parentId, overdue);
        return tasks.list(userId, filter, page, size, sort);
    }

    @PostMapping("/api/v1/tasks")
    public ResponseEntity<TaskResponse> create(@AuthenticationPrincipal UUID userId,
                                               @Valid @RequestBody CreateTaskRequest req) {
        TaskResponse created = tasks.create(userId, req);
        return ResponseEntity.created(URI.create("/api/v1/tasks/" + created.id())).body(created);
    }

    @GetMapping("/api/v1/tasks/{id}")
    public TaskResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return tasks.get(userId, id);
    }

    @PatchMapping("/api/v1/tasks/{id}")
    public TaskResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                               @Valid @RequestBody UpdateTaskRequest req) {
        return tasks.update(userId, id, req);
    }

    @PostMapping("/api/v1/tasks/{id}/complete")
    public CompleteTaskResponse complete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                         @RequestParam(defaultValue = "false") boolean force) {
        return tasks.complete(userId, id, force);
    }

    @PostMapping("/api/v1/tasks/{id}/reopen")
    public TaskResponse reopen(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return tasks.reopen(userId, id);
    }

    @PostMapping("/api/v1/tasks/{id}/skip")
    public CompleteTaskResponse skip(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return tasks.skip(userId, id);
    }

    @DeleteMapping("/api/v1/tasks/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                       @RequestParam(defaultValue = "occurrence") String scope) {
        TaskService.DeleteScope s = "series".equals(scope.toLowerCase(Locale.ROOT))
                ? TaskService.DeleteScope.SERIES : TaskService.DeleteScope.OCCURRENCE;
        tasks.delete(userId, id, s);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/tasks/{id}/subtasks")
    public ResponseEntity<TaskResponse> createSubtask(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                                      @Valid @RequestBody CreateTaskRequest req) {
        TaskResponse created = tasks.createSubtask(userId, id, req);
        return ResponseEntity.created(URI.create("/api/v1/tasks/" + created.id())).body(created);
    }

    @GetMapping("/api/v1/tasks/{id}/subtasks")
    public List<TaskResponse> subtasks(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return tasks.get(userId, id).subtasks();
    }

    // ------------------------------------------------------------ categories

    @GetMapping("/api/v1/task-categories")
    public List<CategoryResponse> categories(@AuthenticationPrincipal UUID userId) {
        return tasks.listCategories(userId);
    }

    @PostMapping("/api/v1/task-categories")
    public ResponseEntity<CategoryResponse> createCategory(@AuthenticationPrincipal UUID userId,
                                                           @Valid @RequestBody CategoryRequest req) {
        CategoryResponse c = tasks.createCategory(userId, req);
        return ResponseEntity.created(URI.create("/api/v1/task-categories/" + c.id())).body(c);
    }

    @PatchMapping("/api/v1/task-categories/{id}")
    public CategoryResponse updateCategory(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                           @Valid @RequestBody CategoryRequest req) {
        return tasks.updateCategory(userId, id, req);
    }

    @DeleteMapping("/api/v1/task-categories/{id}")
    public ResponseEntity<Void> deleteCategory(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        tasks.deleteCategory(userId, id);
        return ResponseEntity.noContent().build();
    }
}
