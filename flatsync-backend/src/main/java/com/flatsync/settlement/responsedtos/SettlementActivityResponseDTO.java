package com.flatsync.settlement.responsedtos;

import com.flatsync.settlement.enums.SettlementActivityType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementActivityResponseDTO {
    private UUID id;
    private UUID settlementId;
    private UUID actorId;
    private String actorName;
    private SettlementActivityType activityType;
    private Map<String, Object> metadata;
    private Instant createdAt;
}
