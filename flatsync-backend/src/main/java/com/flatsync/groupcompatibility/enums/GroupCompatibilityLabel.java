package com.flatsync.groupcompatibility.enums;

public enum GroupCompatibilityLabel {
    EXCELLENT_MATCH("Excellent match"),
    GREAT_MATCH("Great match"),
    GOOD_MATCH("Good match"),
    SOME_DIFFERENCES("Some differences"),
    LOW_COMPATIBILITY("Low compatibility"),
    INSUFFICIENT_DATA("Not enough preferences");

    private final String displayLabel;

    GroupCompatibilityLabel(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public static GroupCompatibilityLabel fromScore(Integer score) {
        if (score == null) return INSUFFICIENT_DATA;
        if (score >= 90) return EXCELLENT_MATCH;
        if (score >= 75) return GREAT_MATCH;
        if (score >= 60) return GOOD_MATCH;
        if (score >= 40) return SOME_DIFFERENCES;
        return LOW_COMPATIBILITY;
    }
}
