package com.flatsync.settlement.service;

import com.flatsync.settlement.requestdtos.SettlementCorrectionRequestDTO;
import com.flatsync.settlement.responsedtos.SettlementResponseDTO;

import java.util.UUID;

public interface SettlementCorrectionService {
    SettlementResponseDTO requestCorrection(UUID userId, UUID settlementId, SettlementCorrectionRequestDTO request);
    SettlementResponseDTO confirmCorrection(UUID userId, UUID correctionId);
    SettlementResponseDTO rejectCorrection(UUID userId, UUID correctionId);
}
