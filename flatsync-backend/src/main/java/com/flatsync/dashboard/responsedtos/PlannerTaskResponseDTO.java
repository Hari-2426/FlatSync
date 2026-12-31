package com.flatsync.dashboard.responsedtos;

import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.taskrotation.enums.RecurrenceType;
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
public class PlannerTaskResponseDTO {
    private UUID id; // null when projected
    private String key;
    private String title;
    private TaskCategory category;
    private String categoryLabel;
    private TaskPriority priority;
    private TaskStatus status;
    private Instant dueAt;
    private String dueTimeLabel;
    private boolean overdue;
    private boolean completed;
    private boolean recurring;
    private RecurrenceType recurrenceType;
    private String recurrenceLabel;
    private boolean projected;
    private UUID scheduleId;
    private boolean canComplete;
    private boolean canReopen;
    private boolean hasPendingSwap;
}
