package com.flatsync.task.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskDetailsResponseDTO {
    private TaskResponseDTO task;
    private String nextRotationAssigneeName;
    private String recurrenceSummary;
    private boolean canComplete;
    private boolean canReopen;
    private boolean canEdit;
    private boolean canAssign;
    private boolean canClaim;
    private boolean canRequestSwap;
    private boolean canDelete;
    private List<TaskActivityResponseDTO> activities;
}
