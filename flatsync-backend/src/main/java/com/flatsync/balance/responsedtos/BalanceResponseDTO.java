package com.flatsync.balance.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BalanceResponseDTO {
    private BigDecimal myNetBalance;
    private BigDecimal myPendingSent;
    private BigDecimal myPendingReceived;
    private boolean zeroSumValid;
    private boolean allSettled;
    private List<MemberBalanceResponseDTO> members;
    private List<SuggestedSettlementResponseDTO> suggestions;
}
