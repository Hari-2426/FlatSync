package com.flatsync.task.requestdtos;

import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTaskRequestDTO {

    @Size(max = 160, message = "Title must be at most 160 characters")
    private String title;

    @Size(max = 1000, message = "Description must be at most 1000 characters")
    private String description;

    private TaskCategory category;
    private TaskPriority priority;
    private Instant dueAt;

    /** THIS_OCCURRENCE | THIS_AND_FUTURE */
    private String editScope;
}
