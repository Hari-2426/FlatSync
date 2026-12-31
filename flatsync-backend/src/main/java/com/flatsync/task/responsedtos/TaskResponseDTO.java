package com.flatsync.task.responsedtos;

import com.flatsync.task.enums.AssignmentType;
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
public class TaskResponseDTO {
    private UUID id;
    private UUID householdId;
    private String title;
    private String description;
    private TaskCategory category;
    private String categoryLabel;
    private String categoryIcon;
    private TaskPriority priority;
    private TaskStatus status;
    private boolean overdue;
    private Instant dueAt;

    private UUID createdByUserId;
    private String createdByName;

    private UUID assigneeMembershipId;
    private UUID assigneeUserId;
    private String assigneeName;
    private String assigneeAvatarUrl;
    private AssignmentType assignmentType;
    private boolean assignedToMe;

    private UUID scheduleId;
    private Instant scheduledOccurrenceAt;
    private RecurrenceType recurrenceType;
    private boolean recurring;
    private boolean projected; // true only for unmaterialized calendar preview entries

    private UUID completedByUserId;
    private String completedByName;
    private Instant completedAt;
    private String completionNote;

    private boolean hasPendingSwap;
    private long version;
    private Instant createdAt;
    private Instant updatedAt;
}
