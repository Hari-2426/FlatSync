package com.flatsync.authentication.validator;

import com.flatsync.authentication.exception.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight sliding-window in-memory rate limiter for OTP email requests
 * (per email address and per client IP) to prevent email bombing without Redis.
 */
@Component
public class OtpRateLimiter {

    private static final long WINDOW_SECONDS = 3600L;

    private final Map<String, Deque<Instant>> emailBuckets = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> ipBuckets = new ConcurrentHashMap<>();

    @Value("${app.otp.rate-limit.per-email-per-hour:5}")
    private int maxPerEmailPerHour;

    @Value("${app.otp.rate-limit.per-ip-per-hour:15}")
    private int maxPerIpPerHour;

    public void checkAndRecord(String normalizedEmail, String clientIp) {
        Instant now = Instant.now();
        enforceLimit(emailBuckets, normalizedEmail, maxPerEmailPerHour, now,
                "Too many verification code requests for this email. Please try again later.");
        if (clientIp != null && !clientIp.isBlank()) {
            enforceLimit(ipBuckets, clientIp, maxPerIpPerHour, now,
                    "Too many verification code requests from your network. Please try again later.");
        }
    }

    private void enforceLimit(
            Map<String, Deque<Instant>> store,
            String key,
            int maxAllowed,
            Instant now,
            String errorMessage
    ) {
        Deque<Instant> timestamps = store.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            Instant cutoff = now.minusSeconds(WINDOW_SECONDS);
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxAllowed) {
                throw new TooManyRequestsException("RATE_LIMIT_EXCEEDED", errorMessage);
            }
            timestamps.addLast(now);
        }
    }
}
