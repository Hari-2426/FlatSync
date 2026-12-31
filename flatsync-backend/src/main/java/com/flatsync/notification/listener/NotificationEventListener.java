package com.flatsync.notification.listener;

import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Listens for domain NotificationEvents within the originating transaction so that:
 * - Rolled-back business transactions never persist orphan notifications.
 * - Offline recipients still receive full persistent notification history.
 * - WebSocket delivery is strictly deferred to TransactionSynchronization.afterCommit().
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;

    @EventListener
    public void onNotificationEvent(NotificationEvent event) {
        try {
            notificationService.processEvent(event);
        } catch (Exception ex) {
            // Never allow notification errors to break core business transactions
            log.warn("Notification event processing failed type={} recipientId={}",
                    event != null ? event.getType() : null,
                    event != null ? event.getRecipientId() : null,
                    ex);
        }
    }
}
