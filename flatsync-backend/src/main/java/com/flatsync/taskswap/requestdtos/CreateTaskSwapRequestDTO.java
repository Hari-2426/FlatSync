package com.flatsync.taskswap.requestdtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTaskSwapRequestDTO {

    @NotNull(message = "offeredTaskId is required")
    private UUID offeredTaskId;

    @NotNull(message = "requestedTaskId is required")
    private UUID requestedTaskId;

    @Size(max = 500, message = "Message must be at most 500 characters")
    private String message;
}
