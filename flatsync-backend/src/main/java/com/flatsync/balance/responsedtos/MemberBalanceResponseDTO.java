package com.flatsync.balance.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberBalanceResponseDTO {
    private UUID userId;
    private String displayName;
    private String avatarUrl;
    private boolean activeMember;
    private BigDecimal netBalance;
    private BigDecimal totalPaid;
    private BigDecimal totalShare;
    private BigDecimal settlementsSent;
    private BigDecimal settlementsReceived;
}
