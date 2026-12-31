package com.flatsync.household.service;

import com.flatsync.household.requestdtos.UpdateHouseholdRuleRequestDTO;
import com.flatsync.household.responsedtos.HouseholdRuleResponseDTO;

import java.util.List;
import java.util.UUID;

public interface HouseholdRuleService {

    List<HouseholdRuleResponseDTO> getRules(UUID userId, UUID householdId);

    List<HouseholdRuleResponseDTO> replaceRules(UUID adminId, UUID householdId, UpdateHouseholdRuleRequestDTO request);

    List<HouseholdRuleResponseDTO> importFromLinkedListing(UUID adminId, UUID householdId);
}
