package com.flatsync.task.service;

import com.flatsync.task.responsedtos.TaskResponseDTO;

import java.util.UUID;

public interface TaskAssignmentService {
    TaskResponseDTO claimTask(UUID userId, UUID taskId);
    TaskResponseDTO assignTask(UUID actorId, UUID taskId, UUID targetUserId);
}
