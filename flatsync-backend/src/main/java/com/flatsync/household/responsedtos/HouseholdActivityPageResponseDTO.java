package com.flatsync.household.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseholdActivityPageResponseDTO {

    private List<HouseholdActivityResponseDTO> items;
    private String nextCursor;
    private boolean hasMore;
}
