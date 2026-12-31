package com.flatsync.messaging.validator;

import com.flatsync.messaging.constants.MessagingConstants;
import com.flatsync.messaging.exception.InvalidMessageException;
import org.springframework.stereotype.Component;

@Component
public class MessageValidator {

    public String validateAndSanitizeContent(String raw) {
        if (raw == null) {
            throw new InvalidMessageException("EMPTY_MESSAGE", "Message content cannot be empty.");
        }
        // Normalize line endings and strip leading/trailing blank whitespace while preserving interior newlines
        String normalized = raw.replace("\r\n", "\n").replace("\r", "\n").trim();
        if (normalized.isEmpty()) {
            throw new InvalidMessageException("EMPTY_MESSAGE", "Message content cannot be empty.");
        }
        if (normalized.length() > MessagingConstants.MAX_MESSAGE_LENGTH) {
            throw new InvalidMessageException(
                    "MESSAGE_TOO_LONG",
                    "Message cannot exceed " + MessagingConstants.MAX_MESSAGE_LENGTH + " characters."
            );
        }
        return normalized;
    }

    public int clampHistoryLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return MessagingConstants.DEFAULT_HISTORY_LIMIT;
        }
        return Math.min(limit, MessagingConstants.MAX_HISTORY_LIMIT);
    }
}
