package com.flatsync.taskrotation.scheduler;

import com.flatsync.taskrotation.constants.TaskRotationConstants;
import com.flatsync.taskrotation.service.TaskRotationService;
import com.flatsync.taskswap.service.TaskSwapService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Generates upcoming recurring task occurrences within the rolling 7-day window
 * and expires stale swap requests safely using DB locks + unique constraints.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecurringTaskScheduler {

    private final TaskRotationService rotationService;
    private final TaskSwapService swapService;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${flatsync.tasks.generation-interval-ms:300000}", initialDelayString = "20000")
    public void runRecurringGeneration() {
        try {
            Instant windowEnd = clock.instant().plus(Duration.ofDays(TaskRotationConstants.ROLLING_WINDOW_DAYS));
            int count = rotationService.generateDueOccurrences(windowEnd);
            if (count > 0) {
                log.info("Generated {} recurring task occurrence(s)", count);
            }
            int expired = swapService.expireStaleSwaps();
            if (expired > 0) {
                log.info("Expired {} stale task swap request(s)", expired);
            }
        } catch (Exception ex) {
            log.warn("RecurringTaskScheduler run failed: {}", ex.getMessage());
        }
    }
}
