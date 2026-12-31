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
public class SuggestedSettlementResponseDTO {
    private UUID fromUserId;
    private String fromUserName;
    private String fromAvatarUrl;
    private UUID toUserId;
    private String toUserName;
    private String toAvatarUrl;
    private BigDecimal amount;
    private BigDecimal pendingReservedAmount;
    private BigDecimal remainingAmount;
    private boolean involvesMe;
}
