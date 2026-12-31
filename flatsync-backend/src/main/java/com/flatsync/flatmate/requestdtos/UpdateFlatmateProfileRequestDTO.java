package com.flatsync.flatmate.requestdtos;

import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.preference.enums.RoomSharingPreference;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateFlatmateProfileRequestDTO {

    @NotNull(message = "Discovery intent is required.")
    private FlatmateIntent intent;

    private DiscoveryVisibility visibility;

    private UUID linkedListingId;

    @Size(max = 300, message = "Bio cannot exceed 300 characters.")
    private String overrideBio;

    @Size(max = 100)
    private String overrideCity;

    private List<@Size(max = 80) String> overrideLocalities;

    @DecimalMin(value = "0.0", message = "Minimum budget cannot be negative.")
    private BigDecimal overrideMinBudget;

    @DecimalMin(value = "0.0", message = "Maximum budget cannot be negative.")
    private BigDecimal overrideMaxBudget;

    private LocalDate overrideMoveInDate;

    private Boolean overrideFlexibleMove;

    private RoomSharingPreference overrideRoomPref;

    private Boolean showFoodPreference;
    private Boolean showSmoking;
    private Boolean showDrinking;
    private Boolean showCleanliness;
    private Boolean showSleepSchedule;
    private Boolean showPetPreference;
    private Boolean showGuestFrequency;
    private Boolean showWorkingMode;
    private Boolean showPersonality;
}
