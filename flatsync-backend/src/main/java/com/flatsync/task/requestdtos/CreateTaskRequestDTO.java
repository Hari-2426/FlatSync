package com.flatsync.task.requestdtos;

import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.taskrotation.enums.AssignmentMode;
import com.flatsync.taskrotation.enums.RecurrenceType;
import com.flatsync.taskrotation.enums.RecurrenceUnit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
public class CreateTaskRequestDTO {

    @NotBlank(message = "Task title is required")
    @Size(max = 160, message = "Title must be at most 160 characters")
    private String title;

    @Size(max = 1000, message = "Description must be at most 1000 characters")
    private String description;

    private TaskCategory category;

    private TaskPriority priority;

    private Instant dueAt;

    /** SELF | MEMBER | ROTATION | UNASSIGNED */
    private String assignmentChoice;

    private UUID assigneeUserId;

    // Optional recurring schedule config when Repeat != NEVER or assignmentChoice == ROTATION
    private RecurrenceType recurrenceType;
    private Integer recurrenceInterval;
    private RecurrenceUnit recurrenceUnit;
    private List<Integer> recurrenceDays; // ISO weekday 1..7 for WEEKLY
    private Integer targetDayOfMonth;
    private LocalTime localDueTime;
    private String timezone;
    private LocalDate startDate;
    private LocalDate endDate;
    private AssignmentMode assignmentMode;
    private List<UUID> rotationMemberUserIds;
    private UUID startingMemberUserId;
    private Boolean skipUnavailable;
}
