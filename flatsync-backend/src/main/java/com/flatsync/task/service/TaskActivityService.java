package com.flatsync.task.service;

import com.flatsync.task.enums.TaskActivityType;
import com.flatsync.task.responsedtos.TaskActivityResponseDTO;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface TaskActivityService {
    void record(UUID householdId, UUID taskId, UUID actorId, TaskActivityType type, Map<String, Object> metadata);
    List<TaskActivityResponseDTO> getTaskActivities(UUID userId, UUID taskId, int limit);
    List<TaskActivityResponseDTO> getHouseholdActivities(UUID userId, UUID householdId, int limit);
}
