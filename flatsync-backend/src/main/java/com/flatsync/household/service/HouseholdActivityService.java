package com.flatsync.household.service;

import com.flatsync.household.enums.HouseholdActivityType;
import com.flatsync.household.responsedtos.HouseholdActivityPageResponseDTO;

import java.util.Map;
import java.util.UUID;

public interface HouseholdActivityService {

    void record(UUID householdId, UUID actorId, HouseholdActivityType type, UUID referenceId, Map<String, Object> metadata);

    HouseholdActivityPageResponseDTO getFeed(UUID userId, UUID householdId, String cursor, Integer limit);
}
