package com.flatsync.flatmate.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlatmateSearchResponseDTO {
    private List<FlatmateCardResponseDTO> items;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean hasNext;
    private String appliedCity;
    private String emptyReason; // NONE | NO_PROFILES_IN_CITY | FILTERS_TOO_RESTRICTIVE | NO_PROFILES_ANYWHERE
    private List<String> availableCities;
}
