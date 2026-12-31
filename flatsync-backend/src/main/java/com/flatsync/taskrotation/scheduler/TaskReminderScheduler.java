package com.flatsync.taskrotation.scheduler;

import com.flatsync.taskrotation.service.TaskRotationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskReminderScheduler {

    private final TaskRotationService rotationService;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${flatsync.tasks.reminder-interval-ms:60000}", initialDelayString = "30000")
    public void runReminderDispatch() {
        try {
            int sent = rotationService.dispatchDueReminders(clock.instant());
            if (sent > 0) {
                log.info("Dispatched {} task reminder notification(s)", sent);
            }
        } catch (Exception ex) {
            log.warn("TaskReminderScheduler run failed: {}", ex.getMessage());
        }
    }
}
