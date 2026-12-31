package com.flatsync.balance.service;

import com.flatsync.balance.responsedtos.SuggestedSettlementResponseDTO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface DebtSimplificationService {
    List<SuggestedSettlementResponseDTO> simplify(
            UUID householdId,
            UUID viewerId,
            Map<UUID, BigDecimal> netBalances,
            Map<UUID, String> names,
            Map<UUID, String> avatars
    );
}
