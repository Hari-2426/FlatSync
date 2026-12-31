package com.flatsync.task.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskSummaryResponseDTO {
    private long todayPending;
    private long todayCompleted;
    private long overdueCount;
    private long myPending;
    private long unassignedCount;
    private long pendingSwapsForMe;
    private int todayCompletionPct;
}
