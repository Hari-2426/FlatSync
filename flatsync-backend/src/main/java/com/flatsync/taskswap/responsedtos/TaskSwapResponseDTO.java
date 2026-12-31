package com.flatsync.taskswap.responsedtos;

import com.flatsync.taskswap.enums.TaskSwapStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskSwapResponseDTO {
    private UUID id;
    private UUID householdId;
    private UUID requesterId;
    private String requesterName;
    private String requesterAvatarUrl;
    private UUID recipientId;
    private String recipientName;
    private String recipientAvatarUrl;

    private UUID offeredTaskId;
    private String offeredTaskTitle;
    private Instant offeredTaskDueAt;

    private UUID requestedTaskId;
    private String requestedTaskTitle;
    private Instant requestedTaskDueAt;

    private String message;
    private TaskSwapStatus status;
    private boolean incoming;
    private Instant expiresAt;
    private Instant respondedAt;
    private Instant createdAt;
}
