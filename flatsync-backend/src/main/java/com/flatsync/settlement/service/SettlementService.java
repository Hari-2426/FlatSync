package com.flatsync.settlement.service;

import com.flatsync.settlement.requestdtos.CreateSettlementRequestDTO;
import com.flatsync.settlement.responsedtos.SettlementHistoryResponseDTO;
import com.flatsync.settlement.responsedtos.SettlementResponseDTO;

import java.util.List;
import java.util.UUID;

public interface SettlementService {
    SettlementResponseDTO createSettlement(UUID userId, CreateSettlementRequestDTO request);
    List<SettlementResponseDTO> listSettlements(UUID userId, String statusFilter);
    SettlementHistoryResponseDTO getSettlementDetails(UUID userId, UUID settlementId);
    SettlementResponseDTO confirmSettlement(UUID userId, UUID settlementId, String note);
    SettlementResponseDTO rejectSettlement(UUID userId, UUID settlementId, String reason);
    SettlementResponseDTO cancelSettlement(UUID userId, UUID settlementId);
}
