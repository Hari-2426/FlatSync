package com.flatsync.expense.validator;

import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class ExpenseValidator {

    public String requireClean(String raw, String label, int maxLen) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BadRequestException("VALIDATION_ERROR", label + " is required.");
        }
        String c = raw.trim();
        if (c.length() > maxLen) {
            throw new BadRequestException("VALIDATION_ERROR", label + " must be at most " + maxLen + " characters.");
        }
        return c;
    }

    public String cleanOptional(String raw, int maxLen) {
        if (raw == null) return null;
        String c = raw.trim();
        if (c.isEmpty()) return null;
        if (c.length() > maxLen) {
            throw new BadRequestException("VALIDATION_ERROR", "Field must be at most " + maxLen + " characters.");
        }
        return c;
    }

    public void validatePositiveAmount(BigDecimal amount, String label) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("INVALID_AMOUNT", label + " must be greater than zero.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("INVALID_PRECISION", label + " can have at most two decimal places.");
        }
    }

    public String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
