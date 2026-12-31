package com.flatsync.profile.responsedtos;

import com.flatsync.profile.enums.UserPurposeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurposeResponseDTO {

    private List<UserPurposeType> purposes;
    private boolean requiresDiscoverySteps;
}
