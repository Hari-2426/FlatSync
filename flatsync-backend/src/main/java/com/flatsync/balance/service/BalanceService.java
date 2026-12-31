package com.flatsync.balance.service;

import com.flatsync.balance.responsedtos.BalanceBreakdownResponseDTO;
import com.flatsync.balance.responsedtos.BalanceResponseDTO;
import com.flatsync.balance.responsedtos.SuggestedSettlementResponseDTO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface BalanceService {
    BalanceResponseDTO getMyBalances(UUID userId);
    BalanceResponseDTO getHouseholdBalances(UUID householdId, UUID viewerId);
    BigDecimal getMemberNetBalance(UUID householdId, UUID userId);
    Map<UUID, BigDecimal> getAllNetBalances(UUID householdId);
    List<BalanceBreakdownResponseDTO> getMyBreakdown(UUID userId);
    List<SuggestedSettlementResponseDTO> getSuggestions(UUID userId);
    void assertMemberCanLeaveHousehold(UUID householdId, UUID userId);
    void assertHouseholdCanArchive(UUID householdId);
}
