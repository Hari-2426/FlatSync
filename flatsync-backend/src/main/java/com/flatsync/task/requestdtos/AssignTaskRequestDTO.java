package com.flatsync.task.requestdtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignTaskRequestDTO {
    /** Null to unassign (admin only) */
    private UUID assigneeUserId;
}
