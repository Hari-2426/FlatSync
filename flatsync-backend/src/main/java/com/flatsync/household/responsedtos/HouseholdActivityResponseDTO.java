package com.flatsync.household.responsedtos;

import com.flatsync.household.enums.HouseholdActivityType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseholdActivityResponseDTO {

    private UUID id;
    private HouseholdActivityType activityType;
    private String actorName;
    private String actorAvatarUrl;
    private String description;
    private UUID referenceId;
    private Map<String, Object> metadata;
    private Instant createdAt;
}
