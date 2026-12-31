package com.flatsync.task.requestdtos;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompleteTaskRequestDTO {

    @Size(max = 500, message = "Completion note must be at most 500 characters")
    private String completionNote;
}
