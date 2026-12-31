package com.flatsync.task.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.task.responsedtos.TaskActivityResponseDTO;
import com.flatsync.task.service.TaskActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
@Tag(name = "Task Activity", description = "Historical task activity feed.")
public class TaskActivityController {

    private final TaskActivityService activityService;

    @GetMapping("/{taskId}/activities")
    @Operation(summary = "Get activity history for a task")
    public ResponseEntity<ApiResponseDTO<List<TaskActivityResponseDTO>>> getTaskActivities(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task activity loaded",
                activityService.getTaskActivities(UUID.fromString(jwt.getSubject()), taskId, limit)));
    }
}
