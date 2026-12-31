package com.flatsync.flatmate.service;

import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.flatmate.responsedtos.CompatibilityResponseDTO;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface CompatibilityService {

    CompatibilityResponseDTO calculate(ComparableSnapshot viewer, ComparableSnapshot candidate);

    record ComparableSnapshot(
            FlatmateIntent intent,
            String city,
            List<String> localities,
            BigDecimal minBudget,
            BigDecimal maxBudget,
            BigDecimal monthlyRent, // populated only for HAS_FLAT per room/person basis
            LocalDate moveInDate,
            boolean flexibleMoveIn,
            boolean availableNow,
            FoodPreference foodPreference,
            SmokingHabit smoking,
            DrinkingHabit drinking,
            CleanlinessLevel cleanliness,
            SleepSchedule sleepSchedule,
            PetPreference petPreference
    ) {
    }
}
