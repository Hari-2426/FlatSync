package com.flatsync.notification.validator;

import com.flatsync.exception.BadRequestException;
import com.flatsync.notification.constants.NotificationConstants;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Component
public class NotificationValidator {

    public int clampPageSize(Integer requested) {
        if (requested == null || requested < 1) {
            return NotificationConstants.DEFAULT_PAGE_SIZE;
        }
        return Math.min(requested, NotificationConstants.MAX_PAGE_SIZE);
    }

    public record Cursor(Instant updatedAt, UUID id) {
    }

    public Cursor parseCursor(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(raw.trim()), StandardCharsets.UTF_8);
            int sep = decoded.indexOf('|');
            if (sep <= 0 || sep >= decoded.length() - 1) {
                throw new IllegalArgumentException("Malformed cursor");
            }
            Instant ts = Instant.parse(decoded.substring(0, sep));
            UUID id = UUID.fromString(decoded.substring(sep + 1));
            return new Cursor(ts, id);
        } catch (Exception ex) {
            throw new BadRequestException("INVALID_CURSOR", "Invalid pagination cursor.");
        }
    }

    public String encodeCursor(Instant updatedAt, UUID id) {
        String raw = updatedAt.toString() + "|" + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public String sanitizeText(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        String cleaned = text.replaceAll("[\\p{Cntrl}&&[^\n\t]]", "").trim();
        return cleaned.length() > maxLen ? cleaned.substring(0, maxLen) : cleaned;
    }
}
