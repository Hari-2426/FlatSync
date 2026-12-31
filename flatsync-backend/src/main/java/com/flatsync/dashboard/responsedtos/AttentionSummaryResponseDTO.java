package com.flatsync.dashboard.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttentionSummaryResponseDTO {
    private int totalCount;
    private int page;
    private int size;
    private boolean hasMore;
    private int remainingCount;
    private Map<String, Integer> categoryCounts;
    private List<AttentionItemResponseDTO> items;
}
