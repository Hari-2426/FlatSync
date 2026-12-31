package com.flatsync.taskrotation.requestdtos;

import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.taskrotation.enums.AssignmentMode;
import com.flatsync.taskrotation.enums.RecurrenceType;
import com.flatsync.taskrotation.enums.RecurrenceUnit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTaskScheduleRequestDTO {

    @NotBlank(message = "Schedule title is required")
    @Size(max = 160)
    private String title;

    @Size(max = 1000)
    private String description;

    private TaskCategory category;
    private TaskPriority priority;

    @NotNull(message = "Recurrence type is required")
    private RecurrenceType recurrenceType;

    private Integer recurrenceInterval;
    private RecurrenceUnit recurrenceUnit;
    private List<Integer> recurrenceDays;
    private Integer targetDayOfMonth;

    private LocalTime localDueTime;
    private String timezone;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;
    private LocalDate endDate;

    @NotNull(message = "Assignment mode is required")
    private AssignmentMode assignmentMode;

    private UUID fixedMemberUserId;
    private List<UUID> rotationMemberUserIds;
    private UUID startingMemberUserId;
    private Boolean skipUnavailable;
}
