package com.flatsync.preference.requestdtos;

import com.flatsync.preference.enums.FurnishingPreference;
import com.flatsync.preference.enums.RoomSharingPreference;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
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
public class DiscoveryPreferenceRequestDTO {

    @Size(max = 100, message = "Preferred city must be 100 characters or fewer.")
    private String preferredCity;

    @Size(max = 15, message = "You can add up to 15 preferred localities.")
    private List<@Size(max = 100) String> preferredLocalities;

    @DecimalMin(value = "0.00", message = "Minimum budget cannot be negative.")
    private BigDecimal minimumBudget;

    @DecimalMin(value = "0.00", message = "Maximum budget cannot be negative.")
    private BigDecimal maximumBudget;

    private LocalDate moveInDate;

    private boolean flexibleMoveIn;

    private RoomSharingPreference roomSharingPreference;

    private FurnishingPreference furnishingPreference;
}
