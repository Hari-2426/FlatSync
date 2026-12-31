package com.flatsync.preference.entity;

import com.flatsync.common.entity.BaseEntity;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.GuestFrequency;
import com.flatsync.preference.enums.PersonalityType;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import com.flatsync.preference.enums.WorkingMode;
import com.flatsync.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "lifestyle_preferences",
        uniqueConstraints = @UniqueConstraint(name = "uq_lifestyle_preferences_user_id", columnNames = "user_id")
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LifestylePreference extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lifestyle_preferences_user"))
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "food_preference", length = 30)
    private FoodPreference foodPreference;

    @Enumerated(EnumType.STRING)
    @Column(name = "smoking", length = 30)
    private SmokingHabit smoking;

    @Enumerated(EnumType.STRING)
    @Column(name = "drinking", length = 30)
    private DrinkingHabit drinking;

    @Enumerated(EnumType.STRING)
    @Column(name = "sleep_schedule", length = 30)
    private SleepSchedule sleepSchedule;

    @Enumerated(EnumType.STRING)
    @Column(name = "cleanliness", length = 30)
    private CleanlinessLevel cleanliness;

    @Enumerated(EnumType.STRING)
    @Column(name = "pet_preference", length = 30)
    private PetPreference petPreference;

    @Enumerated(EnumType.STRING)
    @Column(name = "guest_frequency", length = 30)
    private GuestFrequency guestFrequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "working_mode", length = 30)
    private WorkingMode workingMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "personality", length = 30)
    private PersonalityType personality;
}
