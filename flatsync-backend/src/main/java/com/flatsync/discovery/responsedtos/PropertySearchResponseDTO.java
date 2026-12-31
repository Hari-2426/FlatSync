package com.flatsync.discovery.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertySearchResponseDTO {
    private List<PropertyCardResponseDTO> items;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean hasNext;
    private String appliedCity;
    private List<String> availableCities;
    private String emptyReason;
    private Long cityListingCount;
}
