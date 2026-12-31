-- =============================================================================
-- FlatSync Feature 9 — Real-Time Notification Management System (PostgreSQL)
-- Version: V13
-- Creates notifications and notification_preferences tables with strict
-- deduplication, grouping, cursor pagination, and soft deletion support.
-- =============================================================================

CREATE TABLE notifications (
    id                    UUID PRIMARY KEY,
    recipient_id          UUID         NOT NULL,
    actor_id              UUID,
    notification_type     VARCHAR(48)  NOT NULL,
    notification_category VARCHAR(24)  NOT NULL,
    priority              VARCHAR(16)  NOT NULL DEFAULT 'NORMAL',
    title                 VARCHAR(160) NOT NULL,
    message               VARCHAR(500) NOT NULL,
    reference_type        VARCHAR(32),
    reference_id          UUID,
    metadata              JSONB        NOT NULL DEFAULT '{}'::jsonb,
    deduplication_key     VARCHAR(160) NOT NULL,
    group_key             VARCHAR(120),
    group_count           INTEGER      NOT NULL DEFAULT 1,
    is_read               BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at               TIMESTAMPTZ,
    version               BIGINT       NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    deleted_at            TIMESTAMPTZ,

    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_actor FOREIGN KEY (actor_id)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_notifications_type CHECK (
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
            'SECURITY_ALERT'
        )
    ),
    CONSTRAINT chk_notifications_category CHECK (
        notification_category IN (
            'MESSAGES',
            'CONNECTIONS',
            'PROPERTIES',
            'ENQUIRIES',
            'SYSTEM'
        )
    ),
    CONSTRAINT chk_notifications_priority CHECK (
        priority IN ('LOW', 'NORMAL', 'HIGH', 'CRITICAL')
    ),
    CONSTRAINT chk_notifications_group_count CHECK (group_count >= 1),
    CONSTRAINT uq_notifications_recipient_dedup UNIQUE (recipient_id, deduplication_key)
);

-- Recipient feed ordered newest-first (cursor pagination on created_at DESC, id DESC)
CREATE INDEX idx_notifications_recipient_created
    ON notifications (recipient_id, created_at DESC, id DESC)
    WHERE deleted_at IS NULL;

-- Fast unread count & unread tab filtering
CREATE INDEX idx_notifications_recipient_unread
    ON notifications (recipient_id, is_read, created_at DESC, id DESC)
    WHERE deleted_at IS NULL;

-- Category filter tabs
CREATE INDEX idx_notifications_recipient_category
    ON notifications (recipient_id, notification_category, created_at DESC, id DESC)
    WHERE deleted_at IS NULL;

-- Fast lookup for grouping unread messages per conversation
CREATE INDEX idx_notifications_group_unread
    ON notifications (recipient_id, group_key)
    WHERE deleted_at IS NULL AND is_read = FALSE AND group_key IS NOT NULL;

-- Fast lookup when synchronizing read status by reference (e.g. conversation read)
CREATE INDEX idx_notifications_reference_unread
    ON notifications (recipient_id, reference_type, reference_id)
    WHERE deleted_at IS NULL AND is_read = FALSE;

CREATE TABLE notification_preferences (
    id                       UUID PRIMARY KEY,
    user_id                  UUID        NOT NULL,
    message_notifications    BOOLEAN     NOT NULL DEFAULT TRUE,
    connection_notifications BOOLEAN     NOT NULL DEFAULT TRUE,
    property_notifications   BOOLEAN     NOT NULL DEFAULT TRUE,
    enquiry_notifications    BOOLEAN     NOT NULL DEFAULT TRUE,
    system_notifications     BOOLEAN     NOT NULL DEFAULT TRUE,
    sound_enabled            BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_notification_prefs_user UNIQUE (user_id),
    CONSTRAINT fk_notification_prefs_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE
);

-- Backfill safe default preferences for existing users
INSERT INTO notification_preferences (
    id, user_id,
    message_notifications, connection_notifications,
    property_notifications, enquiry_notifications,
    system_notifications, sound_enabled,
    created_at, updated_at
)
SELECT gen_random_uuid(), u.id, TRUE, TRUE, TRUE, TRUE, TRUE, FALSE, NOW(), NOW()
FROM users u
WHERE NOT EXISTS (
    SELECT 1 FROM notification_preferences np WHERE np.user_id = u.id
);
