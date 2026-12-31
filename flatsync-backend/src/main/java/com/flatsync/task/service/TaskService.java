package com.flatsync.task.service;

import com.flatsync.task.requestdtos.CreateTaskRequestDTO;
import com.flatsync.task.requestdtos.TaskFilterRequestDTO;
import com.flatsync.task.requestdtos.UpdateTaskRequestDTO;
import com.flatsync.task.responsedtos.TaskDetailsResponseDTO;
import com.flatsync.task.responsedtos.TaskPageResponseDTO;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.responsedtos.TaskSummaryResponseDTO;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TaskService {
    TaskResponseDTO createTask(UUID userId, CreateTaskRequestDTO request);
    TaskPageResponseDTO listTasks(UUID userId, TaskFilterRequestDTO filter);
    TaskDetailsResponseDTO getTaskDetails(UUID userId, UUID taskId);
    TaskResponseDTO updateTask(UUID userId, UUID taskId, UpdateTaskRequestDTO request);
    void deleteTask(UUID userId, UUID taskId, String scope);
    TaskResponseDTO startTask(UUID userId, UUID taskId);
    TaskResponseDTO completeTask(UUID userId, UUID taskId, String completionNote);
    TaskResponseDTO reopenTask(UUID userId, UUID taskId);
    TaskSummaryResponseDTO getSummary(UUID userId);
    List<TaskResponseDTO> getCalendarTasks(UUID userId, Instant from, Instant to, UUID assigneeUserId, String category, boolean mineOnly);
}
