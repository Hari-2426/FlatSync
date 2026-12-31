package com.flatsync.household.responsedtos;

import com.flatsync.household.enums.HouseholdRuleType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseholdRuleResponseDTO {

    private UUID id;
    private HouseholdRuleType ruleType;
    private String ruleValue;
    private String description;
    private Instant updatedAt;
}
