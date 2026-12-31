package com.flatsync.authentication.validator;

import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight in-memory rate limiter for authenticated password-change requests.
 * Caps attempts per user ID (and client IP) within a sliding window to prevent
 * online guessing of the current password.
 */
@Component
public class ChangePasswordRateLimiter {

    private static final int MAX_ATTEMPTS_PER_WINDOW = 6;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public void checkAndRecord(UUID userId, String clientIp) {
        Instant now = Instant.now();
        recordOrThrow("user:" + userId, now);
        if (clientIp != null && !clientIp.isBlank()) {
            recordOrThrow("ip:" + clientIp, now);
        }
    }

    private void recordOrThrow(String key, Instant now) {
        Deque<Instant> bucket = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (bucket) {
            Instant cutoff = now.minus(WINDOW);
            while (!bucket.isEmpty() && bucket.peekFirst().isBefore(cutoff)) {
                bucket.pollFirst();
            }
            if (bucket.size() >= MAX_ATTEMPTS_PER_WINDOW) {
                throw new BadRequestException(
                        "RATE_LIMIT_EXCEEDED",
                        "Too many password change attempts. Please wait a few minutes and try again."
                );
            }
            bucket.addLast(now);
        }
    }
}
