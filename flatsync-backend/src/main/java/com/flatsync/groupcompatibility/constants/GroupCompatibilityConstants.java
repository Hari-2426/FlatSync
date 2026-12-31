package com.flatsync.groupcompatibility.constants;

public final class GroupCompatibilityConstants {

    private GroupCompatibilityConstants() {
    }

    // Household lifestyle weights (sum = 100). Excludes location & budget to avoid double-counting per member.
    public static final int WEIGHT_FOOD = 15;
    public static final int WEIGHT_SMOKING = 15;
    public static final int WEIGHT_DRINKING = 10;
    public static final int WEIGHT_CLEANLINESS = 20;
    public static final int WEIGHT_SLEEP = 15;
    public static final int WEIGHT_GUESTS = 15;
    public static final int WEIGHT_PETS = 10;

    public static final int TOTAL_WEIGHT = 100;
    public static final int DEFAULT_MIN_COMPARABLE_FACTORS = 3;
    public static final String DEFAULT_AVG_WEIGHT = "0.70";
    public static final String DEFAULT_MIN_WEIGHT = "0.30";
}
