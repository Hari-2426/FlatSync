-- =============================================================================
-- FlatSync Feature 12 — Household Tasks, Chores & Automatic Rotation System
-- Version: V15
-- Creates task_schedules, task_rotation_members, household_tasks,
-- task_assignments, task_swap_requests, task_activities, task_reminders,
-- and extends notifications/notification_preferences for TASKS.
-- =============================================================================

-- 1. TASK SCHEDULES (created before household_tasks so FK can reference it)
CREATE TABLE task_schedules (
    id                  UUID PRIMARY KEY,
    household_id        UUID         NOT NULL,
    created_by          UUID         NOT NULL,
    title               VARCHAR(160) NOT NULL,
    description         VARCHAR(1000),
    category            VARCHAR(40)  NOT NULL,
    priority            VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',
    recurrence_type     VARCHAR(16)  NOT NULL,
    recurrence_interval INTEGER      NOT NULL DEFAULT 1,
    recurrence_unit     VARCHAR(16),
    recurrence_days     VARCHAR(64),
    target_day_of_month INTEGER,
    local_due_time      TIME         NOT NULL DEFAULT '20:00:00',
    timezone            VARCHAR(64)  NOT NULL DEFAULT 'Asia/Kolkata',
    start_date          DATE         NOT NULL,
    end_date            DATE,
    assignment_mode     VARCHAR(16)  NOT NULL DEFAULT 'ROUND_ROBIN',
    fixed_membership_id UUID,
    next_occurrence_at  TIMESTAMPTZ,
    last_generated_at   TIMESTAMPTZ,
    rotation_cursor     INTEGER      NOT NULL DEFAULT 0,
    skip_unavailable    BOOLEAN      NOT NULL DEFAULT FALSE,
    status              VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    version             BIGINT       NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_ts_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_ts_creator FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ts_fixed_member FOREIGN KEY (fixed_membership_id)
        REFERENCES household_members (id) ON DELETE SET NULL,
    CONSTRAINT chk_ts_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_ts_recurrence_type CHECK (recurrence_type IN ('DAILY', 'WEEKLY', 'MONTHLY', 'CUSTOM')),
    CONSTRAINT chk_ts_recurrence_unit CHECK (recurrence_unit IS NULL OR recurrence_unit IN ('DAYS', 'WEEKS')),
    CONSTRAINT chk_ts_interval CHECK (recurrence_interval >= 1 AND recurrence_interval <= 365),
    CONSTRAINT chk_ts_target_dom CHECK (target_day_of_month IS NULL OR (target_day_of_month >= 1 AND target_day_of_month <= 31)),
    CONSTRAINT chk_ts_assignment_mode CHECK (assignment_mode IN ('FIXED_MEMBER', 'ROUND_ROBIN', 'UNASSIGNED')),
    CONSTRAINT chk_ts_status CHECK (status IN ('ACTIVE', 'PAUSED', 'ENDED')),
    CONSTRAINT chk_ts_cursor CHECK (rotation_cursor >= 0)
);

CREATE INDEX idx_ts_household_status ON task_schedules (household_id, status);
CREATE INDEX idx_ts_due_active ON task_schedules (next_occurrence_at) WHERE status = 'ACTIVE' AND next_occurrence_at IS NOT NULL;

-- 2. TASK ROTATION MEMBERS
CREATE TABLE task_rotation_members (
    id             UUID PRIMARY KEY,
    schedule_id    UUID        NOT NULL,
    membership_id  UUID        NOT NULL,
    rotation_order INTEGER     NOT NULL,
    active         BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_trm_schedule FOREIGN KEY (schedule_id)
        REFERENCES task_schedules (id) ON DELETE CASCADE,
    CONSTRAINT fk_trm_membership FOREIGN KEY (membership_id)
        REFERENCES household_members (id) ON DELETE CASCADE,
    CONSTRAINT chk_trm_order CHECK (rotation_order >= 0),
    CONSTRAINT uq_trm_schedule_member UNIQUE (schedule_id, membership_id)
);

CREATE INDEX idx_trm_schedule_order ON task_rotation_members (schedule_id, active, rotation_order);

-- 3. HOUSEHOLD TASKS
CREATE TABLE household_tasks (
    id                      UUID PRIMARY KEY,
    household_id            UUID         NOT NULL,
    created_by              UUID         NOT NULL,
    title                   VARCHAR(160) NOT NULL,
    description             VARCHAR(1000),
    category                VARCHAR(40)  NOT NULL,
    priority                VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',
    status                  VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    due_at                  TIMESTAMPTZ,
    schedule_id             UUID,
    scheduled_occurrence_at TIMESTAMPTZ,
    completed_by            UUID,
    completed_at            TIMESTAMPTZ,
    completion_note         VARCHAR(500),
    version                 BIGINT       NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    deleted_at              TIMESTAMPTZ,

    CONSTRAINT fk_ht_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_ht_creator FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ht_schedule FOREIGN KEY (schedule_id)
        REFERENCES task_schedules (id) ON DELETE SET NULL,
    CONSTRAINT fk_ht_completed_by FOREIGN KEY (completed_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_ht_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_ht_status CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

-- Prevents duplicate recurring task generation even across deleted occurrences / concurrent workers
CREATE UNIQUE INDEX uq_ht_schedule_occurrence
    ON household_tasks (schedule_id, scheduled_occurrence_at)
    WHERE schedule_id IS NOT NULL AND scheduled_occurrence_at IS NOT NULL;

CREATE INDEX idx_ht_household_due ON household_tasks (household_id, status, due_at) WHERE deleted_at IS NULL;
CREATE INDEX idx_ht_household_schedule ON household_tasks (household_id, schedule_id) WHERE deleted_at IS NULL AND schedule_id IS NOT NULL;
CREATE INDEX idx_ht_household_created ON household_tasks (household_id, created_at DESC) WHERE deleted_at IS NULL;

-- 4. TASK ASSIGNMENTS (history preserved; strictly one ACTIVE assignee per task)
CREATE TABLE task_assignments (
    id              UUID PRIMARY KEY,
    task_id         UUID        NOT NULL,
    membership_id   UUID        NOT NULL,
    assigned_by     UUID,
    assignment_type VARCHAR(20) NOT NULL,
    assigned_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ended_at        TIMESTAMPTZ,
    status          VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',

    CONSTRAINT fk_ta_task FOREIGN KEY (task_id)
        REFERENCES household_tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_ta_membership FOREIGN KEY (membership_id)
        REFERENCES household_members (id) ON DELETE CASCADE,
    CONSTRAINT fk_ta_assigned_by FOREIGN KEY (assigned_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_ta_type CHECK (assignment_type IN ('MANUAL', 'SELF_ASSIGNED', 'ROTATION', 'SWAP', 'REASSIGNED')),
    CONSTRAINT chk_ta_status CHECK (status IN ('ACTIVE', 'ENDED'))
);

CREATE UNIQUE INDEX uq_ta_active_task
    ON task_assignments (task_id)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_ta_membership_status ON task_assignments (membership_id, status);
CREATE INDEX idx_ta_task_history ON task_assignments (task_id, assigned_at DESC);

-- 5. TASK SWAP REQUESTS
CREATE TABLE task_swap_requests (
    id                UUID PRIMARY KEY,
    household_id      UUID        NOT NULL,
    requester_id      UUID        NOT NULL,
    recipient_id      UUID        NOT NULL,
    offered_task_id   UUID        NOT NULL,
    requested_task_id UUID        NOT NULL,
    message           VARCHAR(500),
    status            VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    expires_at        TIMESTAMPTZ NOT NULL,
    responded_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version           BIGINT      NOT NULL DEFAULT 0,

    CONSTRAINT fk_tsr_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_tsr_requester FOREIGN KEY (requester_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tsr_recipient FOREIGN KEY (recipient_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tsr_offered_task FOREIGN KEY (offered_task_id)
        REFERENCES household_tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_tsr_requested_task FOREIGN KEY (requested_task_id)
        REFERENCES household_tasks (id) ON DELETE CASCADE,
    CONSTRAINT chk_tsr_diff_users CHECK (requester_id <> recipient_id),
    CONSTRAINT chk_tsr_diff_tasks CHECK (offered_task_id <> requested_task_id),
    CONSTRAINT chk_tsr_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'EXPIRED'))
);

-- Prevent conflicting pending swaps involving the same task
CREATE UNIQUE INDEX uq_tsr_pending_offered
    ON task_swap_requests (offered_task_id)
    WHERE status = 'PENDING';

CREATE UNIQUE INDEX uq_tsr_pending_requested
    ON task_swap_requests (requested_task_id)
    WHERE status = 'PENDING';

CREATE INDEX idx_tsr_household_status ON task_swap_requests (household_id, status, created_at DESC);
CREATE INDEX idx_tsr_recipient_status ON task_swap_requests (recipient_id, status);
CREATE INDEX idx_tsr_requester_status ON task_swap_requests (requester_id, status);
CREATE INDEX idx_tsr_pending_expiry ON task_swap_requests (expires_at) WHERE status = 'PENDING';

-- 6. TASK ACTIVITIES
CREATE TABLE task_activities (
    id            UUID PRIMARY KEY,
    household_id  UUID        NOT NULL,
    task_id       UUID        NOT NULL,
    actor_id      UUID,
    activity_type VARCHAR(48) NOT NULL,
    metadata      JSONB       NOT NULL DEFAULT '{}'::jsonb,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_tact_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_tact_task FOREIGN KEY (task_id)
        REFERENCES household_tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_tact_actor FOREIGN KEY (actor_id)
        REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_tact_task_created ON task_activities (task_id, created_at DESC, id DESC);
CREATE INDEX idx_tact_household_created ON task_activities (household_id, created_at DESC, id DESC);

-- 7. TASK REMINDERS (idempotent delivery keys)
CREATE TABLE task_reminders (
    id            UUID PRIMARY KEY,
    task_id       UUID         NOT NULL,
    membership_id UUID         NOT NULL,
    reminder_type VARCHAR(24)  NOT NULL,
    dedup_key     VARCHAR(180) NOT NULL,
    scheduled_at  TIMESTAMPTZ  NOT NULL,
    sent_at       TIMESTAMPTZ,
    status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_tr_task FOREIGN KEY (task_id)
        REFERENCES household_tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_tr_membership FOREIGN KEY (membership_id)
        REFERENCES household_members (id) ON DELETE CASCADE,
    CONSTRAINT chk_tr_type CHECK (reminder_type IN ('DUE_SOON', 'OVERDUE')),
    CONSTRAINT chk_tr_status CHECK (status IN ('PENDING', 'SENT', 'CANCELLED', 'SKIPPED')),
    CONSTRAINT uq_tr_dedup UNIQUE (dedup_key)
);

CREATE INDEX idx_tr_pending_due ON task_reminders (scheduled_at) WHERE status = 'PENDING';
CREATE INDEX idx_tr_task_status ON task_reminders (task_id, status);
CREATE INDEX idx_tr_membership_status ON task_reminders (membership_id, status);

-- 8. EXTEND NOTIFICATIONS FOR TASKS CATEGORY & TYPES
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
            'TASK_ROTATION_UPDATED'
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
            'SYSTEM'
        )
    );

ALTER TABLE notification_preferences
    ADD COLUMN IF NOT EXISTS task_notifications BOOLEAN NOT NULL DEFAULT TRUE;
