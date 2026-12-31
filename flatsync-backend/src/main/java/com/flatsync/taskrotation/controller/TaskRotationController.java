package com.flatsync.taskrotation.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.taskrotation.requestdtos.CreateTaskScheduleRequestDTO;
import com.flatsync.taskrotation.requestdtos.UpdateTaskScheduleRequestDTO;
import com.flatsync.taskrotation.responsedtos.RotationPreviewResponseDTO;
import com.flatsync.taskrotation.responsedtos.TaskScheduleResponseDTO;
import com.flatsync.taskrotation.service.TaskScheduleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/task-schedules")
@RequiredArgsConstructor
@Tag(name = "Task Rotations", description = "Recurring household schedules and automatic Round Robin rotation.")
public class TaskRotationController {

    private final TaskScheduleService scheduleService;

    @PostMapping
    @Operation(summary = "Create a recurring task schedule or rotation")
    public ResponseEntity<ApiResponseDTO<TaskScheduleResponseDTO>> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTaskScheduleRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Schedule created",
                scheduleService.createSchedule(UUID.fromString(jwt.getSubject()), request)));
    }

    @GetMapping
    @Operation(summary = "List recurring schedules for current household")
    public ResponseEntity<ApiResponseDTO<List<TaskScheduleResponseDTO>>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Schedules loaded",
                scheduleService.listSchedules(UUID.fromString(jwt.getSubject()))));
    }

    @GetMapping("/{scheduleId}")
    @Operation(summary = "Get schedule details")
    public ResponseEntity<ApiResponseDTO<TaskScheduleResponseDTO>> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID scheduleId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Schedule loaded",
                scheduleService.getSchedule(UUID.fromString(jwt.getSubject()), scheduleId)));
    }

    @PutMapping("/{scheduleId}")
    @Operation(summary = "Update a recurring schedule or rotation order")
    public ResponseEntity<ApiResponseDTO<TaskScheduleResponseDTO>> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID scheduleId,
            @Valid @RequestBody UpdateTaskScheduleRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Schedule updated",
                scheduleService.updateSchedule(UUID.fromString(jwt.getSubject()), scheduleId, request)));
    }

    @PostMapping("/{scheduleId}/pause")
    @Operation(summary = "Pause recurring task generation")
    public ResponseEntity<ApiResponseDTO<TaskScheduleResponseDTO>> pause(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID scheduleId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Schedule paused",
                scheduleService.pauseSchedule(UUID.fromString(jwt.getSubject()), scheduleId)));
    }

    @PostMapping("/{scheduleId}/resume")
    @Operation(summary = "Resume a paused schedule")
    public ResponseEntity<ApiResponseDTO<TaskScheduleResponseDTO>> resume(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID scheduleId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Schedule resumed",
                scheduleService.resumeSchedule(UUID.fromString(jwt.getSubject()), scheduleId)));
    }

    @PostMapping("/{scheduleId}/end")
    @Operation(summary = "End a recurring schedule permanently")
    public ResponseEntity<ApiResponseDTO<TaskScheduleResponseDTO>> end(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID scheduleId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Schedule ended",
                scheduleService.endSchedule(UUID.fromString(jwt.getSubject()), scheduleId)));
    }

    @GetMapping("/{scheduleId}/preview")
    @Operation(summary = "Preview upcoming rotation assignments")
    public ResponseEntity<ApiResponseDTO<RotationPreviewResponseDTO>> preview(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID scheduleId,
            @RequestParam(defaultValue = "4") int count
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Rotation preview loaded",
                scheduleService.previewSchedule(UUID.fromString(jwt.getSubject()), scheduleId, count)));
    }
}
