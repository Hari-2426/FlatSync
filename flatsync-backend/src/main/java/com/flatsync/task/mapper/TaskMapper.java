package com.flatsync.task.mapper;

import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.task.entity.TaskAssignment;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class TaskMapper {

    public TaskResponseDTO toDTO(
            HouseholdTask t,
            TaskAssignment activeAssignment,
            UUID viewerUserId,
            Map<UUID, String> avatarUrlMap,
            boolean hasPendingSwap,
            Instant now
    ) {
        boolean overdue = t.getDueAt() != null
                && t.getDueAt().isBefore(now)
                && (t.getStatus() == TaskStatus.PENDING || t.getStatus() == TaskStatus.IN_PROGRESS);

        UUID assigneeUserId = null;
        UUID assigneeMembershipId = null;
        String assigneeName = null;
        String assigneeAvatarUrl = null;
        if (activeAssignment != null && activeAssignment.getMembership() != null) {
            assigneeMembershipId = activeAssignment.getMembership().getId();
            assigneeUserId = activeAssignment.getMembership().getUser().getId();
            assigneeName = activeAssignment.getMembership().getUser().getFullName();
            assigneeAvatarUrl = avatarUrlMap.get(assigneeUserId);
        }

        return TaskResponseDTO.builder()
                .id(t.getId())
                .householdId(t.getHousehold().getId())
                .title(t.getTitle())
                .description(t.getDescription())
                .category(t.getCategory())
                .categoryLabel(t.getCategory().getLabel())
                .categoryIcon(t.getCategory().getIcon())
                .priority(t.getPriority())
                .status(t.getStatus())
                .overdue(overdue)
                .dueAt(t.getDueAt())
                .createdByUserId(t.getCreatedBy().getId())
                .createdByName(t.getCreatedBy().getFullName())
                .assigneeMembershipId(assigneeMembershipId)
                .assigneeUserId(assigneeUserId)
                .assigneeName(assigneeName)
                .assigneeAvatarUrl(assigneeAvatarUrl)
                .assignmentType(activeAssignment != null ? activeAssignment.getAssignmentType() : null)
                .assignedToMe(assigneeUserId != null && assigneeUserId.equals(viewerUserId))
                .scheduleId(t.getSchedule() != null ? t.getSchedule().getId() : null)
                .scheduledOccurrenceAt(t.getScheduledOccurrenceAt())
                .recurrenceType(t.getSchedule() != null ? t.getSchedule().getRecurrenceType() : null)
                .recurring(t.getSchedule() != null)
                .projected(false)
                .completedByUserId(t.getCompletedBy() != null ? t.getCompletedBy().getId() : null)
                .completedByName(t.getCompletedBy() != null ? t.getCompletedBy().getFullName() : null)
                .completedAt(t.getCompletedAt())
                .completionNote(t.getCompletionNote())
                .hasPendingSwap(hasPendingSwap)
                .version(t.getVersion())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
