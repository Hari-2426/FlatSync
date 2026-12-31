package com.flatsync.household.validator;

import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;

@Component
public class HouseholdValidator {

    private static final SecureRandom RNG = new SecureRandom();
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // unambiguous chars
    private static final Set<String> VALID_BHK = Set.of("RK_1", "BHK_1", "BHK_2", "BHK_3", "BHK_4", "BHK_5_PLUS");
    private static final Set<String> VALID_PROPERTY_TYPES = Set.of("APARTMENT", "INDEPENDENT_HOUSE", "VILLA", "STUDIO", "OTHER");
    private static final Set<String> VALID_FURNISHING = Set.of("FULLY_FURNISHED", "SEMI_FURNISHED", "UNFURNISHED");

    public String requireClean(String val, String fieldName, int maxLen) {
        if (val == null || val.isBlank()) {
            throw new BadRequestException("VALIDATION_FAILED", fieldName + " is required.");
        }
        String cleaned = val.trim();
        if (cleaned.length() > maxLen) {
            throw new BadRequestException("VALIDATION_FAILED", fieldName + " exceeds maximum length.");
        }
        return cleaned;
    }

    public String cleanOptional(String val, int maxLen) {
        if (val == null || val.isBlank()) return null;
        String cleaned = val.trim();
        return cleaned.length() > maxLen ? cleaned.substring(0, maxLen) : cleaned;
    }

    public String validateBhk(String bhk) {
        if (bhk == null || bhk.isBlank()) {
            throw new BadRequestException("INVALID_BHK", "BHK configuration is required.");
        }
        String norm = bhk.trim().toUpperCase();
        if (!VALID_BHK.contains(norm)) {
            throw new BadRequestException("INVALID_BHK", "Unsupported BHK configuration.");
        }
        return norm;
    }

    public String validateOptionalPropertyType(String val) {
        if (val == null || val.isBlank()) return null;
        String norm = val.trim().toUpperCase();
        if (!VALID_PROPERTY_TYPES.contains(norm)) {
            throw new BadRequestException("INVALID_PROPERTY_TYPE", "Unsupported property type.");
        }
        return norm;
    }

    public String validateOptionalFurnishing(String val) {
        if (val == null || val.isBlank()) return null;
        String norm = val.trim().toUpperCase();
        if (!VALID_FURNISHING.contains(norm)) {
            throw new BadRequestException("INVALID_FURNISHING", "Unsupported furnishing status.");
        }
        return norm;
    }

    /** Generates a 32-byte URL-safe cryptographic invitation token. */
    public String generateSecureToken() {
        byte[] bytes = new byte[32];
        RNG.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Generates a human-readable 10-character code like XXXX-XXXX-XX (~50 bits entropy). */
    public String generateReadableCode() {
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 8; i++) {
            if (i == 4) sb.append('-');
            sb.append(CODE_ALPHABET.charAt(RNG.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    public String normalizeCode(String raw) {
        if (raw == null) return "";
        return raw.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
    }

    public String hashSecret(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
