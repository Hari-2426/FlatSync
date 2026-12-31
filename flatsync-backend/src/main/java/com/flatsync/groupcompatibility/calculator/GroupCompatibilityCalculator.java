package com.flatsync.groupcompatibility.calculator;

import com.flatsync.groupcompatibility.constants.GroupCompatibilityConstants;
import com.flatsync.groupcompatibility.enums.GroupCompatibilityLabel;
import com.flatsync.groupcompatibility.responsedtos.CompatibilityFactorResponseDTO;
import com.flatsync.groupcompatibility.responsedtos.GroupCompatibilityResponseDTO;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.GuestFrequency;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure, deterministic Group Compatibility Calculator.
 *
 * Formula (unchanged):
 *   GROUP_SCORE = (AVERAGE_INDIVIDUAL_SCORE * averageWeight) + (MINIMUM_INDIVIDUAL_SCORE * minimumWeight)
 * Default weights: 0.70 / 0.30 (configurable; validated to sum to 1.00).
 *
 * Factor classification (unrounded aggregate percentage):
 *   80-100% -> COMPATIBLE ("Compatible")
 *   50-79%  -> PARTIALLY_COMPATIBLE ("Partially compatible")
 *   < 50%   -> DIFFERENT ("Different")
 *   no data -> UNAVAILABLE ("Not enough information")
 *
 * Privacy guarantees:
 * - Never returns which member produced the minimum score.
 * - Never returns individual member scores or raw individual lifestyle enum values.
 * - For single-member comparisons (compared == 1), hides exact per-factor score percentages
 *   and displays privacy-safe explanation text so individual preferences aren't exposed.
 */
@Component
public class GroupCompatibilityCalculator {

    private static final List<String> FACTOR_ORDER = List.of(
            "cleanliness", "food", "smoking", "sleep", "guests", "drinking", "pets"
    );

    private static final Map<String, FactorMeta> FACTOR_META = Map.of(
            "cleanliness", new FactorMeta("Cleanliness", GroupCompatibilityConstants.WEIGHT_CLEANLINESS,
                    "Similar cleanliness expectations.", "Somewhat aligned cleanliness styles.",
                    "Different cleanliness styles.", "Cleanliness preferences unavailable."),
            "food", new FactorMeta("Food", GroupCompatibilityConstants.WEIGHT_FOOD,
                    "Similar food preferences.", "Different food habits that can often work.",
                    "Different food preferences.", "Food preferences unavailable."),
            "smoking", new FactorMeta("Smoking", GroupCompatibilityConstants.WEIGHT_SMOKING,
                    "Compatible smoking expectations.", "Worth discussing smoking expectations.",
                    "Different smoking expectations.", "Smoking preferences unavailable."),
            "sleep", new FactorMeta("Sleep schedule", GroupCompatibilityConstants.WEIGHT_SLEEP,
                    "Compatible sleeping schedules.", "Moderately aligned sleep routines.",
                    "Different sleep routines.", "Sleep schedule preferences unavailable."),
            "guests", new FactorMeta("Guests", GroupCompatibilityConstants.WEIGHT_GUESTS,
                    "Similar guest preferences.", "Worth aligning on guest frequency.",
                    "Different guest preferences.", "Guest preferences unavailable."),
            "drinking", new FactorMeta("Drinking", GroupCompatibilityConstants.WEIGHT_DRINKING,
                    "Compatible drinking preferences.", "Moderately aligned drinking habits.",
                    "Different drinking preferences.", "Drinking preferences unavailable."),
            "pets", new FactorMeta("Pets", GroupCompatibilityConstants.WEIGHT_PETS,
                    "Similar pet preferences.", "Worth checking comfort with pets.",
                    "Different comfort levels with pets.", "Pet preferences unavailable.")
    );

    private record FactorMeta(
            String label, int weight,
            String matchText, String partialText, String diffText, String unknownText
    ) {
    }

    private final BigDecimal averageWeight;
    private final BigDecimal minimumWeight;
    private final int averageWeightPct;
    private final int minimumWeightPct;
    private final int minComparableFactors;

    public GroupCompatibilityCalculator(
            @Value("${app.group-compatibility.average-weight:" + GroupCompatibilityConstants.DEFAULT_AVG_WEIGHT + "}") BigDecimal averageWeight,
            @Value("${app.group-compatibility.minimum-weight:" + GroupCompatibilityConstants.DEFAULT_MIN_WEIGHT + "}") BigDecimal minimumWeight,
            @Value("${app.group-compatibility.min-comparable-factors:" + GroupCompatibilityConstants.DEFAULT_MIN_COMPARABLE_FACTORS + "}") int minComparableFactors
    ) {
        if (averageWeight == null || minimumWeight == null
                || averageWeight.compareTo(BigDecimal.ZERO) < 0
                || minimumWeight.compareTo(BigDecimal.ZERO) < 0
                || averageWeight.add(minimumWeight).compareTo(BigDecimal.ONE) != 0) {
            throw new IllegalArgumentException("Group compatibility weights must be non-negative and sum to 1.00 (100%).");
        }
        this.averageWeight = averageWeight;
        this.minimumWeight = minimumWeight;
        this.averageWeightPct = averageWeight.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
        this.minimumWeightPct = minimumWeight.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
        this.minComparableFactors = Math.max(1, minComparableFactors);
    }

    /** Exact group score aggregation from already-computed reliable member scores (0..100). */
    public BigDecimal aggregateScores(List<BigDecimal> reliableScores) {
        if (reliableScores == null || reliableScores.isEmpty()) {
            return null;
        }
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal min = reliableScores.get(0);
        for (BigDecimal s : reliableScores) {
            sum = sum.add(s);
            if (s.compareTo(min) < 0) {
                min = s;
            }
        }
        BigDecimal avg = sum.divide(BigDecimal.valueOf(reliableScores.size()), 6, RoundingMode.HALF_UP);
        return avg.multiply(averageWeight)
                .add(min.multiply(minimumWeight))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public GroupCompatibilityResponseDTO calculate(
            LifestylePreference candidatePref,
            List<LifestylePreference> memberPrefs,
            int totalActiveMembers,
            String locationSuitability
    ) {
        List<BigDecimal> reliableMemberScores = new ArrayList<>();
        Map<String, List<BigDecimal>> factorScores = new HashMap<>();

        if (candidatePref != null && memberPrefs != null) {
            for (LifestylePreference mp : memberPrefs) {
                if (mp == null) continue;
                MemberEval eval = comparePair(candidatePref, mp);
                if (eval.comparableCount() >= minComparableFactors && eval.applicableWeight() > 0) {
                    BigDecimal pct = BigDecimal.valueOf(eval.earnedWeight() * 100.0)
                            .divide(BigDecimal.valueOf(eval.applicableWeight()), 4, RoundingMode.HALF_UP);
                    reliableMemberScores.add(pct);
                    eval.scores().forEach((k, ratioPct) ->
                            factorScores.computeIfAbsent(k, x -> new ArrayList<>()).add(ratioPct));
                }
            }
        }

        int compared = reliableMemberScores.size();
        if (compared == 0 || totalActiveMembers <= 0) {
            List<CompatibilityFactorResponseDTO> emptyFactors = new ArrayList<>();
            List<String> unavail = new ArrayList<>();
            for (String key : FACTOR_ORDER) {
                FactorMeta meta = FACTOR_META.get(key);
                unavail.add(meta.unknownText());
                emptyFactors.add(CompatibilityFactorResponseDTO.builder()
                        .factor(key)
                        .label(meta.label())
                        .summary(meta.unknownText())
                        .status("UNKNOWN")
                        .classification("UNAVAILABLE")
                        .classificationLabel("Not enough information")
                        .weightPercent(meta.weight())
                        .scorePercent(null)
                        .build());
            }
            return GroupCompatibilityResponseDTO.builder()
                    .score(null)
                    .scoreDecimal(null)
                    .label(GroupCompatibilityLabel.INSUFFICIENT_DATA.getDisplayLabel())
                    .sufficientData(false)
                    .limitedComparison(false)
                    .comparedMembers(0)
                    .totalActiveMembers(Math.max(0, totalActiveMembers))
                    .comparedFactorsCount(0)
                    .totalFactorsCount(FACTOR_ORDER.size())
                    .averageWeightPct(averageWeightPct)
                    .minimumWeightPct(minimumWeightPct)
                    .coverageText("Not enough preferences to calculate compatibility.")
                    .privacyNote("Household compatibility aggregates shared preferences privately without revealing individual member scores.")
                    .locationSuitability(locationSuitability)
                    .matches(List.of())
                    .discussions(List.of())
                    .unavailableFactors(unavail)
                    .factors(emptyFactors)
                    .build();
        }

        BigDecimal exact = aggregateScores(reliableMemberScores);
        int rounded = Math.max(0, Math.min(100, exact.setScale(0, RoundingMode.HALF_UP).intValue()));
        boolean limited = compared == 1 || compared < totalActiveMembers;
        boolean suppressIndividualDetail = compared == 1;

        List<String> matches = new ArrayList<>();
        List<String> discussions = new ArrayList<>();
        List<String> unavailable = new ArrayList<>();
        List<CompatibilityFactorResponseDTO> factorSummaries = new ArrayList<>();
        int comparedFactorsCount = 0;

        for (String key : FACTOR_ORDER) {
            FactorMeta meta = FACTOR_META.get(key);
            List<BigDecimal> vals = factorScores.get(key);

            if (vals == null || vals.isEmpty()) {
                unavailable.add(meta.unknownText());
                factorSummaries.add(CompatibilityFactorResponseDTO.builder()
                        .factor(key)
                        .label(meta.label())
                        .summary(meta.unknownText())
                        .status("UNKNOWN")
                        .classification("UNAVAILABLE")
                        .classificationLabel("Not enough information")
                        .weightPercent(meta.weight())
                        .scorePercent(null)
                        .build());
                continue;
            }

            comparedFactorsCount += 1;
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal v : vals) sum = sum.add(v);
            // Unrounded average strictly used for classification boundaries!
            BigDecimal unrounded = sum.divide(BigDecimal.valueOf(vals.size()), 6, RoundingMode.HALF_UP);
            double unroundedDouble = unrounded.doubleValue();
            int displayPct = Math.max(0, Math.min(100, unrounded.setScale(0, RoundingMode.HALF_UP).intValue()));

            String classification;
            String classificationLabel;
            String legacyStatus;
            String summary;

            if (unroundedDouble >= 80.0) {
                classification = "COMPATIBLE";
                classificationLabel = "Compatible";
                legacyStatus = "MATCH";
                summary = meta.matchText();
                matches.add(summary);
            } else if (unroundedDouble >= 50.0) {
                classification = "PARTIALLY_COMPATIBLE";
                classificationLabel = "Partially compatible";
                legacyStatus = "PARTIAL";
                summary = meta.partialText();
                discussions.add(summary);
            } else {
                classification = "DIFFERENT";
                classificationLabel = "Different";
                legacyStatus = "DIFFERS";
                summary = meta.diffText();
                discussions.add(summary);
            }

            factorSummaries.add(CompatibilityFactorResponseDTO.builder()
                    .factor(key)
                    .label(meta.label())
                    .summary(suppressIndividualDetail ? "Some preference details are unavailable for privacy." : summary)
                    .status(legacyStatus)
                    .classification(classification)
                    .classificationLabel(classificationLabel)
                    .weightPercent(meta.weight())
                    .scorePercent(suppressIndividualDetail ? null : displayPct)
                    .build());
        }

        String coverageText = compared == 1 && totalActiveMembers == 1
                ? "Based on 1 of 1 household member."
                : compared == 1
                ? "Limited comparison based on 1 of " + totalActiveMembers + " household members."
                : "Based on " + compared + " of " + totalActiveMembers + " household members.";

        String privacyNote = suppressIndividualDetail
                ? "Some preference details are unavailable for privacy because this comparison includes only one household member."
                : "Household compatibility aggregates shared preferences privately without revealing individual member scores.";

        return GroupCompatibilityResponseDTO.builder()
                .score(rounded)
                .scoreDecimal(exact)
                .label(GroupCompatibilityLabel.fromScore(rounded).getDisplayLabel())
                .sufficientData(true)
                .limitedComparison(limited)
                .comparedMembers(compared)
                .totalActiveMembers(totalActiveMembers)
                .comparedFactorsCount(comparedFactorsCount)
                .totalFactorsCount(FACTOR_ORDER.size())
                .averageWeightPct(averageWeightPct)
                .minimumWeightPct(minimumWeightPct)
                .coverageText(coverageText)
                .privacyNote(privacyNote)
                .locationSuitability(locationSuitability)
                .matches(matches)
                .discussions(discussions)
                .unavailableFactors(unavailable)
                .factors(factorSummaries)
                .build();
    }

    private record MemberEval(int applicableWeight, int earnedWeight, int comparableCount, Map<String, BigDecimal> scores) {
    }

    private MemberEval comparePair(LifestylePreference a, LifestylePreference b) {
        int applicable = 0;
        int earned = 0;
        int compared = 0;
        Map<String, BigDecimal> scores = new HashMap<>();

        if (a.getCleanliness() != null && b.getCleanliness() != null) {
            int w = GroupCompatibilityConstants.WEIGHT_CLEANLINESS;
            applicable += w; compared++;
            double ratio = a.getCleanliness() == b.getCleanliness() ? 1.0
                    : (a.getCleanliness() == CleanlinessLevel.MODERATE || b.getCleanliness() == CleanlinessLevel.MODERATE) ? 0.6 : 0.0;
            earned += (int) Math.round(w * ratio);
            scores.put("cleanliness", BigDecimal.valueOf(ratio * 100.0));
        }
        if (a.getSleepSchedule() != null && b.getSleepSchedule() != null) {
            int w = GroupCompatibilityConstants.WEIGHT_SLEEP;
            applicable += w; compared++;
            double ratio = (a.getSleepSchedule() == b.getSleepSchedule()
                    || a.getSleepSchedule() == SleepSchedule.FLEXIBLE
                    || b.getSleepSchedule() == SleepSchedule.FLEXIBLE) ? 1.0 : 0.0;
            earned += (int) Math.round(w * ratio);
            scores.put("sleep", BigDecimal.valueOf(ratio * 100.0));
        }
        if (a.getGuestFrequency() != null && b.getGuestFrequency() != null) {
            int w = GroupCompatibilityConstants.WEIGHT_GUESTS;
            applicable += w; compared++;
            double ratio = a.getGuestFrequency() == b.getGuestFrequency() ? 1.0
                    : (a.getGuestFrequency() == GuestFrequency.OCCASIONALLY || b.getGuestFrequency() == GuestFrequency.OCCASIONALLY) ? 0.6 : 0.0;
            earned += (int) Math.round(w * ratio);
            scores.put("guests", BigDecimal.valueOf(ratio * 100.0));
        }
        if (a.getFoodPreference() != null && b.getFoodPreference() != null) {
            int w = GroupCompatibilityConstants.WEIGHT_FOOD;
            applicable += w; compared++;
            FoodPreference fa = a.getFoodPreference(), fb = b.getFoodPreference();
            double ratio = fa == fb ? 1.0
                    : (fa == FoodPreference.OTHER || fb == FoodPreference.OTHER
                        || (fa == FoodPreference.VEGETARIAN && (fb == FoodPreference.EGGETARIAN || fb == FoodPreference.VEGAN))
                        || (fb == FoodPreference.VEGETARIAN && (fa == FoodPreference.EGGETARIAN || fa == FoodPreference.VEGAN))
                        || (fa == FoodPreference.NON_VEGETARIAN && fb == FoodPreference.EGGETARIAN)
                        || (fb == FoodPreference.NON_VEGETARIAN && fa == FoodPreference.EGGETARIAN)) ? 0.6 : 0.0;
            earned += (int) Math.round(w * ratio);
            scores.put("food", BigDecimal.valueOf(ratio * 100.0));
        }
        if (a.getSmoking() != null && b.getSmoking() != null) {
            int w = GroupCompatibilityConstants.WEIGHT_SMOKING;
            applicable += w; compared++;
            double ratio = a.getSmoking() == b.getSmoking() ? 1.0
                    : (a.getSmoking() == SmokingHabit.OCCASIONALLY || b.getSmoking() == SmokingHabit.OCCASIONALLY) ? 0.5 : 0.0;
            earned += (int) Math.round(w * ratio);
            scores.put("smoking", BigDecimal.valueOf(ratio * 100.0));
        }
        if (a.getDrinking() != null && b.getDrinking() != null) {
            int w = GroupCompatibilityConstants.WEIGHT_DRINKING;
            applicable += w; compared++;
            double ratio = a.getDrinking() == b.getDrinking() ? 1.0
                    : (a.getDrinking() == DrinkingHabit.OCCASIONALLY || b.getDrinking() == DrinkingHabit.OCCASIONALLY) ? 0.6 : 0.0;
            earned += (int) Math.round(w * ratio);
            scores.put("drinking", BigDecimal.valueOf(ratio * 100.0));
        }
        if (a.getPetPreference() != null && b.getPetPreference() != null) {
            int w = GroupCompatibilityConstants.WEIGHT_PETS;
            applicable += w; compared++;
            double ratio = (a.getPetPreference() == b.getPetPreference()
                    || a.getPetPreference() == PetPreference.FLEXIBLE
                    || b.getPetPreference() == PetPreference.FLEXIBLE) ? 1.0 : 0.0;
            earned += (int) Math.round(w * ratio);
            scores.put("pets", BigDecimal.valueOf(ratio * 100.0));
        }

        return new MemberEval(applicable, earned, compared, scores);
    }
}
