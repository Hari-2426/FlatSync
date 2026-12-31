-- =============================================================================
-- FlatSync Feature 11 — Shared Expenses, Splitting, Immutable Ledger,
-- Balances, Debt Simplification & Settlements
-- Version: V16
-- Never cascade-deletes financial history when members leave or households archive.
-- =============================================================================

-- 1. EXPENSES
CREATE TABLE expenses (
    id              UUID           PRIMARY KEY,
    household_id    UUID           NOT NULL,
    created_by      UUID           NOT NULL,
    paid_by         UUID           NOT NULL,
    title           VARCHAR(160)   NOT NULL,
    description     VARCHAR(1000),
    category        VARCHAR(40)    NOT NULL,
    total_amount    NUMERIC(15, 2) NOT NULL,
    currency        VARCHAR(3)     NOT NULL DEFAULT 'INR',
    expense_date    DATE           NOT NULL,
    split_type      VARCHAR(20)    NOT NULL,
    status          VARCHAR(32)    NOT NULL DEFAULT 'POSTED',
    idempotency_key VARCHAR(120),
    payload_hash    VARCHAR(64),
    version         BIGINT         NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ,

    CONSTRAINT fk_exp_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE RESTRICT,
    CONSTRAINT fk_exp_created_by FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_exp_paid_by FOREIGN KEY (paid_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_exp_amount CHECK (total_amount > 0),
    CONSTRAINT chk_exp_currency CHECK (currency = 'INR'),
    CONSTRAINT chk_exp_split_type CHECK (split_type IN ('EQUAL', 'EXACT', 'PERCENTAGE')),
    CONSTRAINT chk_exp_status CHECK (status IN ('PENDING_PAYER_CONFIRMATION', 'POSTED', 'REJECTED', 'REVERSED'))
);

CREATE UNIQUE INDEX uq_exp_idempotency
    ON expenses (household_id, created_by, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX idx_exp_household_date ON expenses (household_id, expense_date DESC, created_at DESC);
CREATE INDEX idx_exp_household_status ON expenses (household_id, status);
CREATE INDEX idx_exp_paid_by ON expenses (household_id, paid_by);

-- 2. EXPENSE SPLITS
CREATE TABLE expense_splits (
    id               UUID           PRIMARY KEY,
    expense_id       UUID           NOT NULL,
    member_id        UUID           NOT NULL,
    membership_id    UUID           NOT NULL,
    share_amount     NUMERIC(15, 2) NOT NULL,
    share_percentage NUMERIC(9, 6),
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_es_expense FOREIGN KEY (expense_id)
        REFERENCES expenses (id) ON DELETE RESTRICT,
    CONSTRAINT fk_es_member FOREIGN KEY (member_id)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_es_membership FOREIGN KEY (membership_id)
        REFERENCES household_members (id) ON DELETE RESTRICT,
    CONSTRAINT chk_es_share_non_neg CHECK (share_amount >= 0),
    CONSTRAINT uq_es_expense_member UNIQUE (expense_id, member_id)
);

CREATE INDEX idx_es_member ON expense_splits (member_id);
CREATE INDEX idx_es_expense ON expense_splits (expense_id);

-- 3. EXPENSE REVISIONS (immutable audit trail)
CREATE TABLE expense_revisions (
    id                UUID        PRIMARY KEY,
    expense_id        UUID        NOT NULL,
    revision_number   INTEGER     NOT NULL,
    previous_snapshot JSONB,
    updated_snapshot  JSONB       NOT NULL,
    action_type       VARCHAR(32) NOT NULL,
    changed_by        UUID        NOT NULL,
    reason            VARCHAR(500),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_er_expense FOREIGN KEY (expense_id)
        REFERENCES expenses (id) ON DELETE RESTRICT,
    CONSTRAINT fk_er_changed_by FOREIGN KEY (changed_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT uq_er_expense_rev UNIQUE (expense_id, revision_number)
);

CREATE INDEX idx_er_expense ON expense_revisions (expense_id, revision_number DESC);

-- 4. IMMUTABLE LEDGER TRANSACTIONS
CREATE TABLE ledger_transactions (
    id              UUID        PRIMARY KEY,
    household_id    UUID        NOT NULL,
    source_type     VARCHAR(32) NOT NULL,
    source_id       UUID        NOT NULL,
    source_revision INTEGER     NOT NULL DEFAULT 1,
    reversal_of     UUID,
    idempotency_key VARCHAR(160) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_lt_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE RESTRICT,
    CONSTRAINT fk_lt_reversal FOREIGN KEY (reversal_of)
        REFERENCES ledger_transactions (id) ON DELETE RESTRICT,
    CONSTRAINT chk_lt_source_type CHECK (source_type IN ('EXPENSE', 'EXPENSE_REVERSAL', 'SETTLEMENT', 'SETTLEMENT_CORRECTION')),
    CONSTRAINT uq_lt_idempotency UNIQUE (idempotency_key)
);

CREATE INDEX idx_lt_household_created ON ledger_transactions (household_id, created_at DESC);
CREATE INDEX idx_lt_source ON ledger_transactions (source_type, source_id);

-- 5. IMMUTABLE LEDGER ENTRIES (each transaction MUST sum to 0.00)
CREATE TABLE household_ledger_entries (
    id             UUID           PRIMARY KEY,
    transaction_id UUID           NOT NULL,
    household_id   UUID           NOT NULL,
    member_id      UUID           NOT NULL,
    membership_id  UUID           NOT NULL,
    signed_amount  NUMERIC(15, 2) NOT NULL,
    entry_type     VARCHAR(32)    NOT NULL,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_hle_tx FOREIGN KEY (transaction_id)
        REFERENCES ledger_transactions (id) ON DELETE RESTRICT,
    CONSTRAINT fk_hle_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE RESTRICT,
    CONSTRAINT fk_hle_member FOREIGN KEY (member_id)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_hle_membership FOREIGN KEY (membership_id)
        REFERENCES household_members (id) ON DELETE RESTRICT,
    CONSTRAINT chk_hle_entry_type CHECK (
        entry_type IN (
            'EXPENSE_PAID',
            'EXPENSE_SHARE',
            'EXPENSE_REVERSAL',
            'SETTLEMENT_SENT',
            'SETTLEMENT_RECEIVED',
            'SETTLEMENT_CORRECTION'
        )
    )
);

CREATE INDEX idx_hle_household_member ON household_ledger_entries (household_id, member_id);
CREATE INDEX idx_hle_tx ON household_ledger_entries (transaction_id);

-- 6. SETTLEMENTS (receiver-confirmed external payment records)
CREATE TABLE settlements (
    id              UUID           PRIMARY KEY,
    household_id    UUID           NOT NULL,
    sender_id       UUID           NOT NULL,
    receiver_id     UUID           NOT NULL,
    amount          NUMERIC(15, 2) NOT NULL,
    currency        VARCHAR(3)     NOT NULL DEFAULT 'INR',
    payment_method  VARCHAR(24)    NOT NULL,
    payment_date    DATE           NOT NULL,
    note            VARCHAR(500),
    status          VARCHAR(28)    NOT NULL DEFAULT 'PENDING_CONFIRMATION',
    idempotency_key VARCHAR(120),
    payload_hash    VARCHAR(64),
    confirmed_at    TIMESTAMPTZ,
    rejected_at     TIMESTAMPTZ,
    cancelled_at    TIMESTAMPTZ,
    version         BIGINT         NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_set_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE RESTRICT,
    CONSTRAINT fk_set_sender FOREIGN KEY (sender_id)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_set_receiver FOREIGN KEY (receiver_id)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_set_diff_users CHECK (sender_id <> receiver_id),
    CONSTRAINT chk_set_amount CHECK (amount > 0),
    CONSTRAINT chk_set_currency CHECK (currency = 'INR'),
    CONSTRAINT chk_set_method CHECK (payment_method IN ('UPI', 'CASH', 'BANK_TRANSFER', 'OTHER')),
    CONSTRAINT chk_set_status CHECK (status IN ('PENDING_CONFIRMATION', 'CONFIRMED', 'REJECTED', 'CANCELLED'))
);

CREATE UNIQUE INDEX uq_set_idempotency
    ON settlements (household_id, sender_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX idx_set_household_status ON settlements (household_id, status, created_at DESC);
CREATE INDEX idx_set_sender ON settlements (household_id, sender_id, status);
CREATE INDEX idx_set_receiver ON settlements (household_id, receiver_id, status);

-- 7. SETTLEMENT ACTIVITIES
CREATE TABLE settlement_activities (
    id            UUID        PRIMARY KEY,
    settlement_id UUID        NOT NULL,
    actor_id      UUID,
    activity_type VARCHAR(48) NOT NULL,
    metadata      JSONB       NOT NULL DEFAULT '{}'::jsonb,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_sa_settlement FOREIGN KEY (settlement_id)
        REFERENCES settlements (id) ON DELETE RESTRICT,
    CONSTRAINT fk_sa_actor FOREIGN KEY (actor_id)
        REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_sa_settlement ON settlement_activities (settlement_id, created_at DESC);

-- 8. SETTLEMENT CORRECTIONS (mutually approved compensating reversals)
CREATE TABLE settlement_corrections (
    id            UUID         PRIMARY KEY,
    settlement_id UUID         NOT NULL,
    requested_by  UUID         NOT NULL,
    reason        VARCHAR(500) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    reviewed_by   UUID,
    reviewed_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_sc_settlement FOREIGN KEY (settlement_id)
        REFERENCES settlements (id) ON DELETE RESTRICT,
    CONSTRAINT fk_sc_requested_by FOREIGN KEY (requested_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_sc_reviewed_by FOREIGN KEY (reviewed_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_sc_status CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED'))
);

CREATE UNIQUE INDEX uq_sc_pending_settlement
    ON settlement_corrections (settlement_id)
    WHERE status = 'PENDING';

-- 9. EXTEND NOTIFICATIONS FOR EXPENSES CATEGORY & TYPES
ALTER TABLE notifications
    DROP CONSTRAINT IF EXISTS chk_notifications_type,
    DROP CONSTRAINT IF EXISTS chk_notifications_category;

ALTER TABLE notifications
    ADD CONSTRAINT chk_notifications_type CHECK (
        notification_type IN (
            'CONNECTION_REQUEST_RECEIVED',
            'CONNECTION_REQUEST_ACCEPTED',
            'NEW_MESSAGE',
            'PROPERTY_ENQUIRY_RECEIVED',
            'PROPERTY_ENQUIRY_ACCEPTED',
            'PROPERTY_ENQUIRY_DECLINED',
            'LISTING_PUBLISHED',
            'LISTING_PAUSED',
            'LISTING_OCCUPIED',
            'LISTING_EXPIRED',
            'SYSTEM_ANNOUNCEMENT',
            'SECURITY_ALERT',
            'HOUSEHOLD_INVITATION_RECEIVED',
            'HOUSEHOLD_JOIN_REQUEST_RECEIVED',
            'HOUSEHOLD_JOIN_REQUEST_APPROVED',
            'HOUSEHOLD_JOIN_REQUEST_REJECTED',
            'HOUSEHOLD_MEMBER_JOINED',
            'HOUSEHOLD_MEMBER_LEFT',
            'HOUSEHOLD_MEMBER_REMOVED',
            'HOUSEHOLD_RULES_UPDATED',
            'HOUSEHOLD_ADMIN_TRANSFER_REQUESTED',
            'HOUSEHOLD_ADMIN_TRANSFERRED',
            'TASK_ASSIGNED',
            'TASK_REASSIGNED',
            'TASK_COMPLETED',
            'TASK_REOPENED',
            'TASK_UPDATED',
            'TASK_CANCELLED',
            'TASK_DUE_SOON',
            'TASK_OVERDUE',
            'TASK_SWAP_REQUESTED',
            'TASK_SWAP_ACCEPTED',
            'TASK_SWAP_REJECTED',
            'TASK_SWAP_CANCELLED',
            'TASK_ROTATION_UPDATED',
            'EXPENSE_ADDED',
            'EXPENSE_UPDATED',
            'EXPENSE_REVERSED',
            'EXPENSE_PAYER_CONFIRMATION_REQUESTED',
            'EXPENSE_PAYER_CONFIRMED',
            'EXPENSE_PAYER_REJECTED',
            'SETTLEMENT_REQUESTED',
            'SETTLEMENT_CONFIRMED',
            'SETTLEMENT_REJECTED',
            'SETTLEMENT_CANCELLED',
            'SETTLEMENT_CORRECTION_REQUESTED',
            'SETTLEMENT_CORRECTION_CONFIRMED'
        )
    ),
    ADD CONSTRAINT chk_notifications_category CHECK (
        notification_category IN (
            'MESSAGES',
            'CONNECTIONS',
            'PROPERTIES',
            'ENQUIRIES',
            'HOUSEHOLD',
            'TASKS',
            'EXPENSES',
            'SYSTEM'
        )
    );

ALTER TABLE notification_preferences
    ADD COLUMN IF NOT EXISTS expense_notifications BOOLEAN NOT NULL DEFAULT TRUE;
