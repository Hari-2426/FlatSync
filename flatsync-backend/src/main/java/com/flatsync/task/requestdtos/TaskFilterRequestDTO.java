package com.flatsync.task.requestdtos;

import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.task.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskFilterRequestDTO {
    private String scope; // MINE | ALL | UNASSIGNED
    private TaskStatus status;
    private TaskCategory category;
    private TaskPriority priority;
    private UUID assigneeUserId;
    private Boolean overdueOnly;
    private String search;
    private String sort; // DUE_ASC | DUE_DESC | PRIORITY_DESC | CREATED_DESC
}
