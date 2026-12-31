package com.flatsync.dashboard.enums;

/**
 * Deterministic attention ordering:
 * 1. OVERDUE
 * 2. FINANCIAL_CONFIRMATION
 * 3. TIME_SENSITIVE_REQUEST
 * 4. DUE_TODAY
 * 5. OTHER_PENDING
 */
public enum AttentionPriority {
    OVERDUE(1),
    FINANCIAL_CONFIRMATION(2),
    TIME_SENSITIVE_REQUEST(3),
    DUE_TODAY(4),
    OTHER_PENDING(5);

    private final int rank;

    AttentionPriority(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }
}
