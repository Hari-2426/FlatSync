package com.flatsync.balance.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BalanceBreakdownResponseDTO {
    private UUID ledgerEntryId;
    private UUID sourceId;
    private String sourceType;
    private String entryType;
    private BigDecimal signedAmount;
    private Instant createdAt;
}
