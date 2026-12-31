package com.flatsync.household.requestdtos;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewJoinRequestDTO {

    @NotNull(message = "Action is required (APPROVE or REJECT).")
    private String action;
}
