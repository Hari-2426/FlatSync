package com.flatsync.household.requestdtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateInvitationRequestDTO {

    private UUID invitedProfileId;

    @Min(1)
    @Max(10)
    private Integer maximumUses;
}
