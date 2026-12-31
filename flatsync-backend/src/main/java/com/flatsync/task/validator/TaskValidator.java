package com.flatsync.task.validator;

import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

@Component
public class TaskValidator {

    public String requireClean(String raw, String label, int maxLen) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BadRequestException("VALIDATION_ERROR", label + " is required.");
        }
        String cleaned = raw.trim();
        if (cleaned.length() > maxLen) {
            throw new BadRequestException("VALIDATION_ERROR", label + " must be at most " + maxLen + " characters.");
        }
        return cleaned;
    }

    public String cleanOptional(String raw, int maxLen) {
        if (raw == null) return null;
        String cleaned = raw.trim();
        if (cleaned.isEmpty()) return null;
        if (cleaned.length() > maxLen) {
            throw new BadRequestException("VALIDATION_ERROR", "Field must be at most " + maxLen + " characters.");
        }
        return cleaned;
    }
}
