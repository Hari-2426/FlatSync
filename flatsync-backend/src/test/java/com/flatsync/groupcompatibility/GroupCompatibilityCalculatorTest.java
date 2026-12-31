package com.flatsync.groupcompatibility;

import com.flatsync.groupcompatibility.calculator.GroupCompatibilityCalculator;
import com.flatsync.groupcompatibility.responsedtos.GroupCompatibilityResponseDTO;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.GuestFrequency;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GroupCompatibilityCalculatorTest {

    private final GroupCompatibilityCalculator calc =
            new GroupCompatibilityCalculator(new BigDecimal("0.70"), new BigDecimal("0.30"), 3);

    @Test
    void weightsMustSumToOne() {
        assertThrows(IllegalArgumentException.class,
                () -> new GroupCompatibilityCalculator(new BigDecimal("0.60"), new BigDecimal("0.30"), 3));
    }

    @Test
    void exactFormula_90_85_65_equals_75_50() {
        BigDecimal res = calc.aggregateScores(List.of(
                new BigDecimal("90"), new BigDecimal("85"), new BigDecimal("65")));
        assertEquals(new BigDecimal("75.50"), res);
    }

    @Test
    void exactFormula_100_100_100_equals_100() {
        BigDecimal res = calc.aggregateScores(List.of(
                new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100")));
        assertEquals(new BigDecimal("100.00"), res);
    }

    @Test
    void exactFormula_95_95_30_equals_60_33() {
        BigDecimal res = calc.aggregateScores(List.of(
                new BigDecimal("95"), new BigDecimal("95"), new BigDecimal("30")));
        assertEquals(new BigDecimal("60.33"), res);
    }

    @Test
    void emptyMembersNeverDividesByZero() {
        GroupCompatibilityResponseDTO res = calc.calculate(fullPref(FoodPreference.VEGETARIAN), List.of(), 0, null);
        assertFalse(res.isSufficientData());
        assertNull(res.getScore());
        assertEquals(0, res.getComparedMembers());
    }

    @Test
    void incompletePreferencesExcludedFromScoreNotTreatedAsZero() {
        LifestylePreference cand = fullPref(FoodPreference.VEGETARIAN);
        LifestylePreference completeMember = fullPref(FoodPreference.VEGETARIAN);
        LifestylePreference sparseMember = LifestylePreference.builder().foodPreference(FoodPreference.NON_VEGETARIAN).build();

        GroupCompatibilityResponseDTO res = calc.calculate(cand, List.of(completeMember, sparseMember), 2, null);
        assertTrue(res.isSufficientData());
        assertTrue(res.isLimitedComparison());
        assertEquals(1, res.getComparedMembers());
        assertEquals(2, res.getTotalActiveMembers());
        assertEquals(100, res.getScore());
    }

    @Test
    void singleMemberComparisonHandledCleanly() {
        LifestylePreference cand = fullPref(FoodPreference.VEGETARIAN);
        LifestylePreference m1 = fullPref(FoodPreference.VEGETARIAN);

        GroupCompatibilityResponseDTO res = calc.calculate(cand, List.of(m1), 1, "Matches your preferred city.");
        assertTrue(res.isSufficientData());
        assertEquals(100, res.getScore());
        assertEquals("Excellent match", res.getLabel());
        assertEquals("Based on 1 of 1 household member.", res.getCoverageText());
        assertEquals(70, res.getAverageWeightPct());
        assertEquals(30, res.getMinimumWeightPct());
        assertEquals(7, res.getTotalFactorsCount());
        // Single-member comparison hides per-factor percentages for privacy
        assertTrue(res.getFactors().stream().allMatch(f -> f.getScorePercent() == null));
        assertTrue(res.getPrivacyNote().toLowerCase().contains("privacy"));
    }

    @Test
    void multiMemberFactorBreakdownClassifiesCleanlyAndTracksUnavailable() {
        LifestylePreference cand = LifestylePreference.builder()
                .cleanliness(CleanlinessLevel.VERY_CLEAN)
                .foodPreference(FoodPreference.VEGETARIAN)
                .smoking(SmokingHabit.NO)
                .sleepSchedule(SleepSchedule.EARLY_BIRD)
                .guestFrequency(GuestFrequency.OCCASIONALLY)
                .build();
        LifestylePreference m1 = LifestylePreference.builder()
                .cleanliness(CleanlinessLevel.VERY_CLEAN)
                .foodPreference(FoodPreference.NON_VEGETARIAN)
                .smoking(SmokingHabit.NO)
                .sleepSchedule(SleepSchedule.EARLY_BIRD)
                .guestFrequency(GuestFrequency.OCCASIONALLY)
                .build();
        LifestylePreference m2 = LifestylePreference.builder()
                .cleanliness(CleanlinessLevel.MODERATE)
                .foodPreference(FoodPreference.EGGETARIAN)
                .smoking(SmokingHabit.OCCASIONALLY)
                .sleepSchedule(SleepSchedule.EARLY_BIRD)
                .guestFrequency(GuestFrequency.OCCASIONALLY)
                .build();

        GroupCompatibilityResponseDTO res = calc.calculate(cand, List.of(m1, m2), 2, null);
        assertTrue(res.isSufficientData());
        assertEquals(5, res.getComparedFactorsCount());
        assertEquals(7, res.getTotalFactorsCount());

        var cleanFactor = res.getFactors().stream().filter(f -> f.getFactor().equals("cleanliness")).findFirst().orElseThrow();
        // (100 + 60) / 2 = 80 -> COMPATIBLE
        assertEquals("COMPATIBLE", cleanFactor.getClassification());
        assertEquals(80, cleanFactor.getScorePercent());

        var foodFactor = res.getFactors().stream().filter(f -> f.getFactor().equals("food")).findFirst().orElseThrow();
        // (0 + 60) / 2 = 30 -> DIFFERENT
        assertEquals("DIFFERENT", foodFactor.getClassification());
        assertEquals(30, foodFactor.getScorePercent());

        var smokingFactor = res.getFactors().stream().filter(f -> f.getFactor().equals("smoking")).findFirst().orElseThrow();
        // (100 + 50) / 2 = 75 -> PARTIALLY_COMPATIBLE
        assertEquals("PARTIALLY_COMPATIBLE", smokingFactor.getClassification());
        assertEquals(75, smokingFactor.getScorePercent());

        var drinkFactor = res.getFactors().stream().filter(f -> f.getFactor().equals("drinking")).findFirst().orElseThrow();
        assertEquals("UNAVAILABLE", drinkFactor.getClassification());
        assertNull(drinkFactor.getScorePercent());
    }

    private LifestylePreference fullPref(FoodPreference food) {
        return LifestylePreference.builder()
                .foodPreference(food)
                .smoking(SmokingHabit.NO)
                .drinking(DrinkingHabit.NO)
                .cleanliness(CleanlinessLevel.VERY_CLEAN)
                .sleepSchedule(SleepSchedule.EARLY_BIRD)
                .guestFrequency(GuestFrequency.OCCASIONALLY)
                .petPreference(PetPreference.FLEXIBLE)
                .build();
    }
}
