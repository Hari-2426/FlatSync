package com.flatsync.settlement.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementHistoryResponseDTO {
    private SettlementResponseDTO settlement;
    private List<SettlementActivityResponseDTO> activities;
}
