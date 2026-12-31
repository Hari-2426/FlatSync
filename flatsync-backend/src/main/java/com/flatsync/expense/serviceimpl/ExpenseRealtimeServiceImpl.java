package com.flatsync.expense.serviceimpl;

import com.flatsync.expense.constants.ExpenseConstants;
import com.flatsync.expense.service.ExpenseRealtimeService;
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
public class ExpenseRealtimeServiceImpl implements ExpenseRealtimeService {

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void publishExpenseEventAfterCommit(
            Collection<UUID> recipientUserIds,
            String eventType,
            UUID householdId,
            UUID referenceId
    ) {
        if (recipientUserIds == null || recipientUserIds.isEmpty()) return;
        Set<UUID> unique = new LinkedHashSet<>(recipientUserIds);
        Runnable job = () -> {
            Map<String, Object> payload = new HashMap<>();
            payload.put("eventType", eventType);
            payload.put("householdId", householdId != null ? householdId.toString() : null);
            payload.put("referenceId", referenceId != null ? referenceId.toString() : null);
            payload.put("timestamp", Instant.now().toString());
            for (UUID uid : unique) {
                try {
                    messagingTemplate.convertAndSendToUser(uid.toString(), ExpenseConstants.DEST_EXPENSE_UPDATES, payload);
                } catch (Exception ex) {
                    log.debug("Failed to deliver expense WS event type={} userId={}", eventType, uid);
                }
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    job.run();
                }
            });
        } else {
            job.run();
        }
    }
}
