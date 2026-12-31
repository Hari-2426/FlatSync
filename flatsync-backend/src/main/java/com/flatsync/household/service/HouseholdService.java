package com.flatsync.household.service;

import com.flatsync.household.requestdtos.CreateHouseholdRequestDTO;
import com.flatsync.household.requestdtos.UpdateHouseholdRequestDTO;
import com.flatsync.household.responsedtos.HouseholdResponseDTO;
import com.flatsync.household.responsedtos.HouseholdSummaryResponseDTO;

import java.util.UUID;

public interface HouseholdService {

    HouseholdResponseDTO getMyHousehold(UUID userId);

    HouseholdResponseDTO getHousehold(UUID userId, UUID householdId);

    HouseholdResponseDTO createHousehold(UUID userId, CreateHouseholdRequestDTO request);

    HouseholdResponseDTO updateHousehold(UUID adminId, UUID householdId, UpdateHouseholdRequestDTO request);

    void archiveHousehold(UUID adminId, UUID householdId);

    HouseholdSummaryResponseDTO getSummaryByLinkedListing(UUID listingId);
}
