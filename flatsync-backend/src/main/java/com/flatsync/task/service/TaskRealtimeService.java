package com.flatsync.task.service;

import java.util.Collection;
import java.util.UUID;

/**
 * Publishes lightweight real-time task state sync events to /user/queue/task-updates
 * strictly AFTER transaction commit, independent of notification mute settings.
 */
public interface TaskRealtimeService {
    void publishTaskEventAfterCommit(Collection<UUID> recipientUserIds, String eventType, UUID householdId, UUID taskId);
}
