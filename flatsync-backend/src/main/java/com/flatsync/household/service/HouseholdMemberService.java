package com.flatsync.household.service;

import com.flatsync.household.requestdtos.TransferAdminRequestDTO;
import com.flatsync.household.responsedtos.AdminTransferResponseDTO;
import com.flatsync.household.responsedtos.HouseholdMemberResponseDTO;

import java.util.List;
import java.util.UUID;

public interface HouseholdMemberService {

    List<HouseholdMemberResponseDTO> getMembers(UUID userId, UUID householdId);

    void removeMember(UUID adminId, UUID householdId, UUID targetUserId);

    void leaveHousehold(UUID userId, UUID householdId);

    AdminTransferResponseDTO requestAdminTransfer(UUID adminId, UUID householdId, TransferAdminRequestDTO request);

    AdminTransferResponseDTO respondToAdminTransfer(UUID userId, UUID transferId, String action);

    void cancelAdminTransfer(UUID adminId, UUID transferId);

    AdminTransferResponseDTO getPendingTransferForUser(UUID userId);
}
