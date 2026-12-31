package com.flatsync.task.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskCategoryResponseDTO {
    private String code;
    private String label;
    private String icon;
}
