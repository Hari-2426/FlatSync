package com.flatsync.task.responsedtos;

import com.flatsync.task.enums.TaskActivityType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskActivityResponseDTO {
    private UUID id;
    private UUID taskId;
    private String taskTitle;
    private UUID actorId;
    private String actorName;
    private String actorAvatarUrl;
    private TaskActivityType activityType;
    private String description;
    private Map<String, Object> metadata;
    private Instant createdAt;
}
