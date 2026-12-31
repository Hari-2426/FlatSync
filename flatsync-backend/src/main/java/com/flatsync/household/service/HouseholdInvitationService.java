package com.flatsync.household.service;

import com.flatsync.household.requestdtos.CreateInvitationRequestDTO;
import com.flatsync.household.responsedtos.HouseholdInvitationResponseDTO;

import java.util.List;
import java.util.UUID;

public interface HouseholdInvitationService {

    HouseholdInvitationResponseDTO createInvitation(UUID adminId, UUID householdId, CreateInvitationRequestDTO request);

    List<HouseholdInvitationResponseDTO> listHouseholdInvitations(UUID adminId, UUID householdId);

    List<HouseholdInvitationResponseDTO> listMyPendingInvitations(UUID userId);

    HouseholdInvitationResponseDTO previewByToken(UUID viewerId, String token);

    HouseholdInvitationResponseDTO previewByCode(UUID viewerId, String code);

    void revokeInvitation(UUID adminId, UUID householdId, UUID invitationId);
}
