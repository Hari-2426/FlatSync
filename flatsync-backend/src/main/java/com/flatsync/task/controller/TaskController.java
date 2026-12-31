package com.flatsync.task.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.requestdtos.CompleteTaskRequestDTO;
import com.flatsync.task.requestdtos.CreateTaskRequestDTO;
import com.flatsync.task.requestdtos.TaskFilterRequestDTO;
import com.flatsync.task.requestdtos.UpdateTaskRequestDTO;
import com.flatsync.task.responsedtos.TaskDetailsResponseDTO;
import com.flatsync.task.responsedtos.TaskPageResponseDTO;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.responsedtos.TaskSummaryResponseDTO;
import com.flatsync.task.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
@Tag(name = "Household Tasks", description = "Create, manage, complete, and view household tasks and calendars.")
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    @Operation(summary = "Create a one-off or recurring household task")
    public ResponseEntity<ApiResponseDTO<TaskResponseDTO>> createTask(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTaskRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task created",
                taskService.createTask(UUID.fromString(jwt.getSubject()), request)));
    }

    @GetMapping
    @Operation(summary = "List household tasks with filtering, search, and sorting")
    public ResponseEntity<ApiResponseDTO<TaskPageResponseDTO>> listTasks(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "MINE") String scope,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskCategory category,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) UUID assigneeUserId,
            @RequestParam(required = false) Boolean overdueOnly,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "DUE_ASC") String sort
    ) {
        TaskFilterRequestDTO filter = TaskFilterRequestDTO.builder()
                .scope(scope)
                .status(status)
                .category(category)
                .priority(priority)
                .assigneeUserId(assigneeUserId)
                .overdueOnly(overdueOnly)
                .search(search)
                .sort(sort)
                .build();
        return ResponseEntity.ok(ApiResponseDTO.ok("Tasks loaded",
                taskService.listTasks(UUID.fromString(jwt.getSubject()), filter)));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get compact task summary counts for the current household")
    public ResponseEntity<ApiResponseDTO<TaskSummaryResponseDTO>> getSummary(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task summary loaded",
                taskService.getSummary(UUID.fromString(jwt.getSubject()))));
    }

    @GetMapping("/calendar")
    @Operation(summary = "Get materialized and projected recurring tasks for a calendar window")
    public ResponseEntity<ApiResponseDTO<List<TaskResponseDTO>>> getCalendar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam(required = false) UUID assigneeUserId,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean mineOnly
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Calendar tasks loaded",
                taskService.getCalendarTasks(UUID.fromString(jwt.getSubject()), from, to, assigneeUserId, category, mineOnly)));
    }

    @GetMapping("/{taskId}")
    @Operation(summary = "Get task details, permissions, and activity history")
    public ResponseEntity<ApiResponseDTO<TaskDetailsResponseDTO>> getDetails(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task details loaded",
                taskService.getTaskDetails(UUID.fromString(jwt.getSubject()), taskId)));
    }

    @PutMapping("/{taskId}")
    @Operation(summary = "Update a task (single occurrence or this and future)")
    public ResponseEntity<ApiResponseDTO<TaskResponseDTO>> updateTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task updated",
                taskService.updateTask(UUID.fromString(jwt.getSubject()), taskId, request)));
    }

    @DeleteMapping("/{taskId}")
    @Operation(summary = "Soft-delete/cancel a task (single occurrence or this and future)")
    public ResponseEntity<ApiResponseDTO<Void>> deleteTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId,
            @RequestParam(defaultValue = "THIS_OCCURRENCE") String scope
    ) {
        taskService.deleteTask(UUID.fromString(jwt.getSubject()), taskId, scope);
        return ResponseEntity.ok(ApiResponseDTO.ok("Task removed"));
    }

    @PostMapping("/{taskId}/start")
    @Operation(summary = "Mark a task as in progress")
    public ResponseEntity<ApiResponseDTO<TaskResponseDTO>> startTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task started",
                taskService.startTask(UUID.fromString(jwt.getSubject()), taskId)));
    }

    @PostMapping("/{taskId}/complete")
    @Operation(summary = "Mark a task as completed")
    public ResponseEntity<ApiResponseDTO<TaskResponseDTO>> completeTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId,
            @Valid @RequestBody(required = false) CompleteTaskRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task completed",
                taskService.completeTask(UUID.fromString(jwt.getSubject()), taskId,
                        request != null ? request.getCompletionNote() : null)));
    }

    @PostMapping("/{taskId}/reopen")
    @Operation(summary = "Reopen a completed task")
    public ResponseEntity<ApiResponseDTO<TaskResponseDTO>> reopenTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task reopened",
                taskService.reopenTask(UUID.fromString(jwt.getSubject()), taskId)));
    }
}
