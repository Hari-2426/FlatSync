package com.flatsync.listing.enums;

public enum ListingStep {
    // Simplified 5-step flow
    SPACE,
    LOCATION_RENT,
    FEATURES,
    PHOTOS,
    REVIEW,

    // Legacy 7-step values kept for backwards compatibility with older clients/links
    PROPERTY,
    LOCATION,
    PRICING,
    AMENITIES,
    PREFERENCES,
    PREVIEW;

    /**
     * Maps any legacy 7-step enum value to its equivalent 5-step value.
     */
    public ListingStep toCanonicalFiveStep() {
        return switch (this) {
            case SPACE, PROPERTY -> SPACE;
            case LOCATION_RENT, LOCATION, PRICING -> LOCATION_RENT;
            case FEATURES, AMENITIES, PREFERENCES -> FEATURES;
            case PHOTOS -> PHOTOS;
            case REVIEW, PREVIEW -> REVIEW;
        };
    }
}
