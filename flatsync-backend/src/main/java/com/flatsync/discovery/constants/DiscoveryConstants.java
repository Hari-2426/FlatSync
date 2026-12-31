package com.flatsync.discovery.constants;

import java.time.ZoneId;
import java.util.Map;

public final class DiscoveryConstants {

    public static final String DISCOVERY_BASE = "/api/v1/discovery";
    public static final String SAVED_LISTINGS_BASE = "/api/v1/saved-listings";

    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final int MAX_PAGE_SIZE = 36;
    public static final int MAX_SUGGESTIONS = 8;

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    /**
     * Common city alias normalization kept consistent with the frontend listing wizard.
     */
    public static final Map<String, String> CITY_ALIASES = Map.ofEntries(
            Map.entry("bangalore", "Bengaluru"),
            Map.entry("blr", "Bengaluru"),
            Map.entry("gurgaon", "Gurugram"),
            Map.entry("bombay", "Mumbai"),
            Map.entry("madras", "Chennai"),
            Map.entry("calcutta", "Kolkata"),
            Map.entry("poona", "Pune"),
            Map.entry("vizag", "Visakhapatnam"),
            Map.entry("cochin", "Kochi"),
            Map.entry("hyd", "Hyderabad"),
            Map.entry("secunderabad", "Hyderabad"),
            Map.entry("new delhi", "Delhi"),
            Map.entry("delhi ncr", "Delhi"),
            Map.entry("amdavad", "Ahmedabad"),
            Map.entry("kovai", "Coimbatore")
    );

    public static String normalizeCity(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return null;
        return CITY_ALIASES.getOrDefault(trimmed.toLowerCase(), trimmed);
    }

    private DiscoveryConstants() {
    }
}
