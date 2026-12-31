package com.flatsync.taskrotation.service;

import com.flatsync.taskrotation.requestdtos.CreateTaskScheduleRequestDTO;
import com.flatsync.taskrotation.requestdtos.UpdateTaskScheduleRequestDTO;
import com.flatsync.taskrotation.responsedtos.RotationPreviewResponseDTO;
import com.flatsync.taskrotation.responsedtos.TaskScheduleResponseDTO;

import java.util.List;
import java.util.UUID;

public interface TaskScheduleService {
    TaskScheduleResponseDTO createSchedule(UUID userId, CreateTaskScheduleRequestDTO request);
    List<TaskScheduleResponseDTO> listSchedules(UUID userId);
    TaskScheduleResponseDTO getSchedule(UUID userId, UUID scheduleId);
    TaskScheduleResponseDTO updateSchedule(UUID userId, UUID scheduleId, UpdateTaskScheduleRequestDTO request);
    TaskScheduleResponseDTO pauseSchedule(UUID userId, UUID scheduleId);
    TaskScheduleResponseDTO resumeSchedule(UUID userId, UUID scheduleId);
    TaskScheduleResponseDTO endSchedule(UUID userId, UUID scheduleId);
    RotationPreviewResponseDTO previewSchedule(UUID userId, UUID scheduleId, int count);
}
