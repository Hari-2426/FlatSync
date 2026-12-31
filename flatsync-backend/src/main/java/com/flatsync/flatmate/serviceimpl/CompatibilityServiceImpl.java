package com.flatsync.flatmate.serviceimpl;

import com.flatsync.flatmate.constants.CompatibilityConstants;
import com.flatsync.flatmate.enums.CompatibilityStatus;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.flatmate.responsedtos.CompatibilityFactorResponseDTO;
import com.flatsync.flatmate.responsedtos.CompatibilityResponseDTO;
import com.flatsync.flatmate.service.CompatibilityService;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CompatibilityServiceImpl implements CompatibilityService {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM");

    @Override
    public CompatibilityResponseDTO calculate(ComparableSnapshot viewer, ComparableSnapshot candidate) {
        List<CompatibilityFactorResponseDTO> factors = new ArrayList<>(9);

        factors.add(evalLocation(viewer, candidate));
        factors.add(evalBudget(viewer, candidate));
        factors.add(evalFood(viewer.foodPreference(), candidate.foodPreference()));
        factors.add(evalSmoking(viewer.smoking(), candidate.smoking()));
        factors.add(evalDrinking(viewer.drinking(), candidate.drinking()));
        factors.add(evalCleanliness(viewer.cleanliness(), candidate.cleanliness()));
        factors.add(evalSleep(viewer.sleepSchedule(), candidate.sleepSchedule()));
        factors.add(evalMoveIn(viewer, candidate));
        factors.add(evalPets(viewer.petPreference(), candidate.petPreference()));

        int applicableWeight = 0;
        int earnedWeight = 0;
        int comparedCount = 0;

        for (CompatibilityFactorResponseDTO f : factors) {
            if (f.getStatus() != CompatibilityStatus.UNKNOWN) {
                applicableWeight += f.getWeight();
                earnedWeight += f.getEarnedPoints();
                comparedCount += 1;
            }
        }

        boolean sufficient = comparedCount >= CompatibilityConstants.MIN_FACTORS_FOR_SCORE && applicableWeight > 0;
        Integer score = null;
        if (sufficient) {
            int raw = (int) Math.round((earnedWeight * 100.0) / applicableWeight);
            score = Math.max(0, Math.min(100, raw));
        }

        return CompatibilityResponseDTO.builder()
                .score(score)
                .comparedFactors(comparedCount)
                .totalPossibleFactors(factors.size())
                .applicableWeight(applicableWeight)
                .earnedWeight(earnedWeight)
                .sufficientData(sufficient)
                .factors(factors)
                .build();
    }

    private CompatibilityFactorResponseDTO evalLocation(ComparableSnapshot v, ComparableSnapshot c) {
        String cDisplay = formatLocation(c.localities(), c.city());
        String vDisplay = formatLocation(v.localities(), v.city());
        int w = CompatibilityConstants.WEIGHT_LOCATION;

        if (isBlank(v.city()) || isBlank(c.city())) {
            return factor("location", "Location", cDisplay, vDisplay, CompatibilityStatus.UNKNOWN, w, 0,
                    "Add preferred cities to compare location compatibility.");
        }
        if (!v.city().trim().equalsIgnoreCase(c.city().trim())) {
            return factor("location", "Location", cDisplay, vDisplay, CompatibilityStatus.DIFFERS, w, 0,
                    "Different accommodation cities.");
        }

        Set<String> vLocs = lowerSet(v.localities());
        Set<String> cLocs = lowerSet(c.localities());

        if (vLocs.isEmpty() || cLocs.isEmpty()) {
            return factor("location", "Location", cDisplay, vDisplay, CompatibilityStatus.MATCH, w, w,
                    "Same preferred city.");
        }

        boolean overlap = vLocs.stream().anyMatch(cLocs::contains);
        if (overlap) {
            return factor("location", "Location", cDisplay, vDisplay, CompatibilityStatus.MATCH, w, w,
                    "Matching preferred locality and city.");
        }

        int partial = (int) Math.round(w * 0.6);
        return factor("location", "Location", cDisplay, vDisplay, CompatibilityStatus.PARTIAL, w, partial,
                "Same city, different preferred localities.");
    }

    private CompatibilityFactorResponseDTO evalBudget(ComparableSnapshot v, ComparableSnapshot c) {
        int w = CompatibilityConstants.WEIGHT_BUDGET;
        BigDecimal vMin = v.intent() == FlatmateIntent.HAS_FLAT && v.monthlyRent() != null ? v.monthlyRent() : v.minBudget();
        BigDecimal vMax = v.intent() == FlatmateIntent.HAS_FLAT && v.monthlyRent() != null ? v.monthlyRent() : v.maxBudget();
        BigDecimal cMin = c.intent() == FlatmateIntent.HAS_FLAT && c.monthlyRent() != null ? c.monthlyRent() : c.minBudget();
        BigDecimal cMax = c.intent() == FlatmateIntent.HAS_FLAT && c.monthlyRent() != null ? c.monthlyRent() : c.maxBudget();

        String vStr = formatBudget(vMin, vMax);
        String cStr = formatBudget(cMin, cMax);

        if ((vMin == null && vMax == null) || (cMin == null && cMax == null)) {
            return factor("budget", "Budget", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0,
                    "Budget details are not available for both profiles.");
        }

        BigDecimal effVMin = vMin != null ? vMin : BigDecimal.ZERO;
        BigDecimal effVMax = vMax != null ? vMax : BigDecimal.valueOf(10_000_000);
        BigDecimal effCMin = cMin != null ? cMin : BigDecimal.ZERO;
        BigDecimal effCMax = cMax != null ? cMax : BigDecimal.valueOf(10_000_000);

        // Overlapping range or rent inside range -> full match
        boolean overlaps = effVMin.compareTo(effCMax) <= 0 && effCMin.compareTo(effVMax) <= 0;
        if (overlaps) {
            return factor("budget", "Budget", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    "Budgets overlap cleanly.");
        }

        // Measure relative gap for proportional partial credit (up to 25% away)
        BigDecimal gap = effVMin.compareTo(effCMax) > 0
                ? effVMin.subtract(effCMax)
                : effCMin.subtract(effVMax);
        BigDecimal ref = effVMin.compareTo(effCMax) > 0 ? effVMin : effCMin;
        if (ref.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal ratio = gap.divide(ref, 4, RoundingMode.HALF_UP);
            if (ratio.compareTo(new BigDecimal("0.25")) <= 0) {
                int partial = Math.max(4, (int) Math.round(w * (1.0 - ratio.doubleValue() * 2.5)));
                return factor("budget", "Budget", cStr, vStr, CompatibilityStatus.PARTIAL, w, partial,
                        "Budgets are close to each other.");
            }
        }

        return factor("budget", "Budget", cStr, vStr, CompatibilityStatus.DIFFERS, w, 0,
                "Budget ranges do not align.");
    }

    private CompatibilityFactorResponseDTO evalFood(FoodPreference v, FoodPreference c) {
        int w = CompatibilityConstants.WEIGHT_FOOD;
        String vStr = prettyEnum(v);
        String cStr = prettyEnum(c);
        if (v == null || c == null) {
            return factor("food", "Food", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0, null);
        }
        if (v == c) {
            return factor("food", "Food", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    "Shared food preference.");
        }
        // Compatible neutral combinations (e.g. Vegetarian & Eggetarian / Vegan; Non-veg is flexible)
        boolean partial = (v == FoodPreference.OTHER || c == FoodPreference.OTHER)
                || (v == FoodPreference.VEGETARIAN && (c == FoodPreference.EGGETARIAN || c == FoodPreference.VEGAN))
                || (c == FoodPreference.VEGETARIAN && (v == FoodPreference.EGGETARIAN || v == FoodPreference.VEGAN))
                || (v == FoodPreference.NON_VEGETARIAN && c == FoodPreference.EGGETARIAN)
                || (c == FoodPreference.NON_VEGETARIAN && v == FoodPreference.EGGETARIAN);
        if (partial) {
            return factor("food", "Food", cStr, vStr, CompatibilityStatus.PARTIAL, w, (int) Math.round(w * 0.6),
                    "Different food habits that are often compatible.");
        }
        return factor("food", "Food", cStr, vStr, CompatibilityStatus.DIFFERS, w, 0,
                "Different food preferences.");
    }

    private CompatibilityFactorResponseDTO evalSmoking(SmokingHabit v, SmokingHabit c) {
        int w = CompatibilityConstants.WEIGHT_SMOKING;
        String vStr = prettyEnum(v);
        String cStr = prettyEnum(c);
        if (v == null || c == null) {
            return factor("smoking", "Smoking", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0, null);
        }
        if (v == c) {
            return factor("smoking", "Smoking", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    "Same smoking preference.");
        }
        if (v == SmokingHabit.OCCASIONALLY || c == SmokingHabit.OCCASIONALLY) {
            return factor("smoking", "Smoking", cStr, vStr, CompatibilityStatus.PARTIAL, w, (int) Math.round(w * 0.5),
                    "Worth discussing smoking boundaries.");
        }
        return factor("smoking", "Smoking", cStr, vStr, CompatibilityStatus.DIFFERS, w, 0,
                "Different smoking preferences.");
    }

    private CompatibilityFactorResponseDTO evalDrinking(DrinkingHabit v, DrinkingHabit c) {
        int w = CompatibilityConstants.WEIGHT_DRINKING;
        String vStr = prettyEnum(v);
        String cStr = prettyEnum(c);
        if (v == null || c == null) {
            return factor("drinking", "Drinking", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0, null);
        }
        if (v == c) {
            return factor("drinking", "Drinking", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    "Same drinking preference.");
        }
        if (v == DrinkingHabit.OCCASIONALLY || c == DrinkingHabit.OCCASIONALLY) {
            return factor("drinking", "Drinking", cStr, vStr, CompatibilityStatus.PARTIAL, w, (int) Math.round(w * 0.6),
                    "Partially aligned drinking habits.");
        }
        return factor("drinking", "Drinking", cStr, vStr, CompatibilityStatus.DIFFERS, w, 0,
                "Different drinking preferences.");
    }

    private CompatibilityFactorResponseDTO evalCleanliness(CleanlinessLevel v, CleanlinessLevel c) {
        int w = CompatibilityConstants.WEIGHT_CLEANLINESS;
        String vStr = prettyEnum(v);
        String cStr = prettyEnum(c);
        if (v == null || c == null) {
            return factor("cleanliness", "Cleanliness", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0, null);
        }
        if (v == c) {
            return factor("cleanliness", "Cleanliness", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    "Matching cleanliness expectations.");
        }
        if (v == CleanlinessLevel.MODERATE || c == CleanlinessLevel.MODERATE) {
            return factor("cleanliness", "Cleanliness", cStr, vStr, CompatibilityStatus.PARTIAL, w, (int) Math.round(w * 0.6),
                    "Close cleanliness expectations.");
        }
        return factor("cleanliness", "Cleanliness", cStr, vStr, CompatibilityStatus.DIFFERS, w, 0,
                "Different cleanliness styles.");
    }

    private CompatibilityFactorResponseDTO evalSleep(SleepSchedule v, SleepSchedule c) {
        int w = CompatibilityConstants.WEIGHT_SLEEP;
        String vStr = prettyEnum(v);
        String cStr = prettyEnum(c);
        if (v == null || c == null) {
            return factor("sleep", "Sleep schedule", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0, null);
        }
        if (v == c || v == SleepSchedule.FLEXIBLE || c == SleepSchedule.FLEXIBLE) {
            return factor("sleep", "Sleep schedule", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    v == c ? "Matching sleep schedule." : "Flexible sleep schedule.");
        }
        return factor("sleep", "Sleep schedule", cStr, vStr, CompatibilityStatus.DIFFERS, w, 0,
                "Different sleep routines.");
    }

    private CompatibilityFactorResponseDTO evalMoveIn(ComparableSnapshot v, ComparableSnapshot c) {
        int w = CompatibilityConstants.WEIGHT_MOVE_IN;
        String vStr = formatMoveIn(v);
        String cStr = formatMoveIn(c);
        boolean vKnown = v.flexibleMoveIn() || v.availableNow() || v.moveInDate() != null;
        boolean cKnown = c.flexibleMoveIn() || c.availableNow() || c.moveInDate() != null;

        if (!vKnown || !cKnown) {
            return factor("moveIn", "Move-in", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0, null);
        }
        if (v.flexibleMoveIn() || c.flexibleMoveIn()) {
            return factor("moveIn", "Move-in", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    "Flexible move-in timeline.");
        }
        LocalDate vDate = v.availableNow() ? LocalDate.now() : v.moveInDate();
        LocalDate cDate = c.availableNow() ? LocalDate.now() : c.moveInDate();
        if (vDate == null || cDate == null) {
            return factor("moveIn", "Move-in", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0, null);
        }
        long diffDays = Math.abs(ChronoUnit.DAYS.between(vDate, cDate));
        if (diffDays <= 14) {
            return factor("moveIn", "Move-in", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    "Aligned move-in dates.");
        }
        if (diffDays <= 45) {
            return factor("moveIn", "Move-in", cStr, vStr, CompatibilityStatus.PARTIAL, w, (int) Math.round(w * 0.6),
                    "Move-in dates are within 6 weeks.");
        }
        return factor("moveIn", "Move-in", cStr, vStr, CompatibilityStatus.DIFFERS, w, 0,
                "Move-in timelines are far apart.");
    }

    private CompatibilityFactorResponseDTO evalPets(PetPreference v, PetPreference c) {
        int w = CompatibilityConstants.WEIGHT_PETS;
        String vStr = prettyEnum(v);
        String cStr = prettyEnum(c);
        if (v == null || c == null) {
            return factor("pets", "Pets", cStr, vStr, CompatibilityStatus.UNKNOWN, w, 0, null);
        }
        if (v == c || v == PetPreference.FLEXIBLE || c == PetPreference.FLEXIBLE) {
            return factor("pets", "Pets", cStr, vStr, CompatibilityStatus.MATCH, w, w,
                    v == c ? "Matching pet preference." : "Flexible on pets.");
        }
        return factor("pets", "Pets", cStr, vStr, CompatibilityStatus.DIFFERS, w, 0,
                "Different comfort levels with pets.");
    }

    private CompatibilityFactorResponseDTO factor(
            String key, String label, String candidateVal, String viewerVal,
            CompatibilityStatus status, int weight, int earned, String explanation
    ) {
        return CompatibilityFactorResponseDTO.builder()
                .factor(key)
                .label(label)
                .candidateValue(candidateVal)
                .viewerValue(viewerVal)
                .status(status)
                .weight(weight)
                .earnedPoints(earned)
                .explanation(explanation)
                .build();
    }

    private String formatLocation(List<String> locs, String city) {
        if (locs != null && !locs.isEmpty() && !isBlank(city)) {
            return locs.get(0) + ", " + city;
        }
        if (!isBlank(city)) return city;
        return "Not shared";
    }

    private String formatBudget(BigDecimal min, BigDecimal max) {
        if (min == null && max == null) return "Not shared";
        if (min != null && max != null && min.compareTo(max) == 0) {
            return "₹" + String.format("%,d", min.longValue());
        }
        if (min != null && max != null) {
            return "₹" + String.format("%,d", min.longValue()) + "–₹" + String.format("%,d", max.longValue());
        }
        if (max != null) return "Up to ₹" + String.format("%,d", max.longValue());
        return "From ₹" + String.format("%,d", min.longValue());
    }

    private String formatMoveIn(ComparableSnapshot s) {
        if (s.flexibleMoveIn()) return "Flexible";
        if (s.availableNow()) return "Now";
        if (s.moveInDate() != null) return s.moveInDate().format(SHORT_DATE);
        return "Not shared";
    }

    private String prettyEnum(Enum<?> e) {
        if (e == null) return "Not shared";
        String lower = e.name().toLowerCase().replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private Set<String> lowerSet(List<String> items) {
        if (items == null) return Set.of();
        return items.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(s -> s.trim().toLowerCase())
                .collect(Collectors.toSet());
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
