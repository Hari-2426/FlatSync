package com.flatsync.household.requestdtos;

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
public class JoinHouseholdRequestDTO {

    private String invitationToken;
    private String invitationCode;
    private UUID listingId;

    @Size(max = 500, message = "Introduction must be 500 characters or fewer.")
    private String message;
}
