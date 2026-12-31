package com.flatsync.task.serviceimpl;

import com.flatsync.task.constants.TaskConstants;
import com.flatsync.task.service.TaskRealtimeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskRealtimeServiceImpl implements TaskRealtimeService {

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void publishTaskEventAfterCommit(
            Collection<UUID> recipientUserIds,
            String eventType,
            UUID householdId,
            UUID taskId
    ) {
        if (recipientUserIds == null || recipientUserIds.isEmpty()) {
            return;
        }
        Set<UUID> uniqueRecipients = new LinkedHashSet<>(recipientUserIds);
        Runnable task = () -> {
            Map<String, Object> payload = new HashMap<>();
            payload.put("eventType", eventType);
            payload.put("householdId", householdId != null ? householdId.toString() : null);
            payload.put("taskId", taskId != null ? taskId.toString() : null);
            payload.put("timestamp", Instant.now().toString());
            for (UUID uid : uniqueRecipients) {
                try {
                    messagingTemplate.convertAndSendToUser(uid.toString(), TaskConstants.DEST_TASK_UPDATES, payload);
                } catch (Exception ex) {
                    log.debug("Failed to deliver task WS event type={} userId={}", eventType, uid);
                }
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }
}
