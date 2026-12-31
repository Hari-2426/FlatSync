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
public class TaskPageResponseDTO {
    private List<TaskResponseDTO> items;
    private int totalCount;
    private TaskSummaryResponseDTO summary;
}
