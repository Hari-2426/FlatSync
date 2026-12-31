package com.flatsync.listing.constants;

public final class ListingConstants {

    public static final String LISTINGS_BASE = "/api/v1/listings";
    public static final String LISTING_IMAGE_URL_PREFIX = "/api/v1/listings/";

    public static final int TITLE_MIN_LENGTH = 10;
    public static final int TITLE_MAX_LENGTH = 120;
    public static final int DESCRIPTION_MIN_LENGTH_FOR_PUBLISH = 30;
    public static final int DESCRIPTION_MAX_LENGTH = 2000;
    public static final int HOUSE_RULES_MAX_LENGTH = 1000;

    public static final int MIN_IMAGES_FOR_PUBLISH = 3;
    public static final int MAX_IMAGES_PER_LISTING = 10;
    public static final long MAX_IMAGE_BYTES = 5L * 1024L * 1024L;

    public static final int MAX_IMAGE_DIMENSION = 8000;
    public static final String MAX_MONEY_VALUE = "10000000.00"; // ₹1 Cr safety cap

    public static final int DEFAULT_VALIDITY_DAYS = 30;

    private ListingConstants() {
    }
}
