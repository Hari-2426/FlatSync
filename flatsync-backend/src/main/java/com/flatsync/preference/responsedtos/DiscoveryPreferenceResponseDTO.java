package com.flatsync.preference.responsedtos;

import com.flatsync.preference.enums.FurnishingPreference;
import com.flatsync.preference.enums.RoomSharingPreference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiscoveryPreferenceResponseDTO {

    private String preferredCity;
    private List<String> preferredLocalities;
    private BigDecimal minimumBudget;
    private BigDecimal maximumBudget;
    private LocalDate moveInDate;
    private boolean flexibleMoveIn;
    private RoomSharingPreference roomSharingPreference;
    private FurnishingPreference furnishingPreference;
}
