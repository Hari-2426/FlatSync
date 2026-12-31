package com.flatsync.household.service;

import com.flatsync.household.requestdtos.JoinHouseholdRequestDTO;
import com.flatsync.household.requestdtos.ReviewJoinRequestDTO;
import com.flatsync.household.responsedtos.HouseholdJoinRequestResponseDTO;

import java.util.List;
import java.util.UUID;

public interface HouseholdJoinRequestService {

    HouseholdJoinRequestResponseDTO submitJoinRequest(UUID applicantId, JoinHouseholdRequestDTO request);

    List<HouseholdJoinRequestResponseDTO> listForHousehold(UUID adminId, UUID householdId);

    List<HouseholdJoinRequestResponseDTO> listMyPending(UUID applicantId);

    HouseholdJoinRequestResponseDTO reviewRequest(UUID adminId, UUID householdId, UUID requestId, ReviewJoinRequestDTO request);

    void cancelRequest(UUID applicantId, UUID requestId);
}
