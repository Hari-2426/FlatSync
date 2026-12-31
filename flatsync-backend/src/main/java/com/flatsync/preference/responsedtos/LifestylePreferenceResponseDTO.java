package com.flatsync.preference.responsedtos;

import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.GuestFrequency;
import com.flatsync.preference.enums.PersonalityType;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import com.flatsync.preference.enums.WorkingMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LifestylePreferenceResponseDTO {

    private FoodPreference foodPreference;
    private SmokingHabit smoking;
    private DrinkingHabit drinking;
    private SleepSchedule sleepSchedule;
    private CleanlinessLevel cleanliness;
    private PetPreference petPreference;
    private GuestFrequency guestFrequency;
    private WorkingMode workingMode;
    private PersonalityType personality;
}
