package com.flatsync.profile.validator;

import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class ProfileValidator {

    private static final Pattern INDIAN_MOBILE_PATTERN = Pattern.compile("^(?:\\+91)?[6-9]\\d{9}$");
    private static final Pattern INDIAN_PIN_PATTERN = Pattern.compile("^[1-9]\\d{5}$");

    public String normalizeAndValidateMobile(String rawMobile) {
        if (rawMobile == null || rawMobile.isBlank()) {
            return null;
        }
        String compact = rawMobile.replaceAll("[\\s\\-()]", "");
        if (!INDIAN_MOBILE_PATTERN.matcher(compact).matches()) {
            throw new BadRequestException("INVALID_MOBILE_NUMBER",
                    "Please enter a valid 10-digit Indian mobile number (with optional +91).");
        }
        return compact.startsWith("+91") ? compact : "+91" + compact;
    }

    public String normalizeAndValidatePinCode(String rawPinCode, String country) {
        String normalized = normalizeText(rawPinCode);
        if (normalized == null) {
            return null;
        }
        boolean isIndia = country == null || country.isBlank() || "india".equalsIgnoreCase(country.trim());
        String compact = normalized.replaceAll("\\s+", "");
        if (isIndia && !INDIAN_PIN_PATTERN.matcher(compact).matches()) {
            throw new BadRequestException("INVALID_PIN_CODE",
                    "Please enter a valid 6-digit Indian PIN code.");
        }
        return compact;
    }

    public String normalizeText(String value) {
        if (value == null) return null;
        String trimmed = value.trim().replaceAll("\\s{2,}", " ");
        return trimmed.isEmpty() ? null : trimmed;
    }
}
