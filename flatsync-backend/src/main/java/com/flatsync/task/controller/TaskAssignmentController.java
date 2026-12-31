package com.flatsync.task.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.task.requestdtos.AssignTaskRequestDTO;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.service.TaskAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
@Tag(name = "Task Assignments", description = "Atomic unassigned task claiming and admin assignment.")
public class TaskAssignmentController {

    private final TaskAssignmentService assignmentService;

    @PostMapping("/{taskId}/claim")
    @Operation(summary = "Atomically claim an unassigned task")
    public ResponseEntity<ApiResponseDTO<TaskResponseDTO>> claimTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task claimed",
                assignmentService.claimTask(UUID.fromString(jwt.getSubject()), taskId)));
    }

    @PostMapping("/{taskId}/assign")
    @Operation(summary = "Assign, reassign, or unassign a task")
    public ResponseEntity<ApiResponseDTO<TaskResponseDTO>> assignTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId,
            @RequestBody(required = false) AssignTaskRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task assignment updated",
                assignmentService.assignTask(UUID.fromString(jwt.getSubject()), taskId,
                        request != null ? request.getAssigneeUserId() : null)));
    }
}
