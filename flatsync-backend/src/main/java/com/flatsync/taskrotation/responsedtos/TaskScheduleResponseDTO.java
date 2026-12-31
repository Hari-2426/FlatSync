package com.flatsync.taskrotation.responsedtos;

import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.taskrotation.enums.AssignmentMode;
import com.flatsync.taskrotation.enums.RecurrenceType;
import com.flatsync.taskrotation.enums.RecurrenceUnit;
import com.flatsync.taskrotation.enums.ScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskScheduleResponseDTO {
    private UUID id;
    private UUID householdId;
    private String title;
    private String description;
    private TaskCategory category;
    private String categoryLabel;
    private String categoryIcon;
    private TaskPriority priority;
    private RecurrenceType recurrenceType;
    private int recurrenceInterval;
    private RecurrenceUnit recurrenceUnit;
    private List<Integer> recurrenceDays;
    private Integer targetDayOfMonth;
    private LocalTime localDueTime;
    private String timezone;
    private LocalDate startDate;
    private LocalDate endDate;
    private String frequencyLabel;
    private AssignmentMode assignmentMode;
    private int rotationCursor;
    private boolean skipUnavailable;
    private ScheduleStatus status;
    private Instant nextOccurrenceAt;
    private Instant lastGeneratedAt;
    private List<RotationParticipantDTO> participants;
    private String currentAssigneeName;
    private String currentAssigneeAvatarUrl;
    private String nextAssigneeName;
    private String nextAssigneeAvatarUrl;
    private List<RotationPreviewResponseDTO.OccurrencePreview> upcomingPreview;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RotationParticipantDTO {
        private UUID membershipId;
        private UUID userId;
        private String displayName;
        private String avatarUrl;
        private int rotationOrder;
        private boolean active;
    }
}
