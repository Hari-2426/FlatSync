package com.flatsync.listing.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyListingsPageResponseDTO {
    private List<ListingSummaryResponseDTO> items;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private Map<String, Long> statusCounts;
}
