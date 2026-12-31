package com.flatsync.flatmate.requestdtos;

import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.flatmate.enums.FlatmateSortType;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.RoomSharingPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import com.flatsync.preference.enums.WorkingMode;
import com.flatsync.profile.enums.Occupation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlatmateFilterRequestDTO {
    private String search;
    private String city;
    private List<String> localities;
    private FlatmateIntent intent;
    private BigDecimal minimumBudget;
    private BigDecimal maximumBudget;
    private RoomSharingPreference roomPreference;
    private Boolean availableNow;
    private Integer moveInWithinDays;
    private LocalDate moveInBy;
    private Occupation occupation;
    private FoodPreference foodPreference;
    private SmokingHabit smoking;
    private DrinkingHabit drinking;
    private CleanlinessLevel cleanliness;
    private SleepSchedule sleepSchedule;
    private PetPreference petPreference;
    private WorkingMode workingMode;
    private FlatmateSortType sort;
    private Integer page;
    private Integer size;
}
