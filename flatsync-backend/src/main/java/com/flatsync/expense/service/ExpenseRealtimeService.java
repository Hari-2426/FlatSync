package com.flatsync.expense.service;

import java.util.Collection;
import java.util.UUID;

public interface ExpenseRealtimeService {
    void publishExpenseEventAfterCommit(Collection<UUID> recipientUserIds, String eventType, UUID householdId, UUID referenceId);
}
