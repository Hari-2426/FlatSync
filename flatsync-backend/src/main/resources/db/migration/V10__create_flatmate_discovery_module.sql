-- ============================================================================
-- FlatSync Flyway V10: Feature 7 — Find a Flatmate
-- Matches live Neon PostgreSQL schema exactly.
-- ============================================================================

CREATE TABLE IF NOT EXISTS flatmate_discovery_profiles (
    id                      UUID PRIMARY KEY,
    user_id                 UUID NOT NULL,
    intent                  VARCHAR(24) NOT NULL,
    visibility              VARCHAR(16) NOT NULL DEFAULT 'HIDDEN',
    linked_listing_id       UUID,
    preferred_city          VARCHAR(100),
    preferred_localities    TEXT,
    minimum_budget          NUMERIC(12, 2),
    maximum_budget          NUMERIC(12, 2),
    move_in_date            DATE,
    flexible_move_in        BOOLEAN NOT NULL DEFAULT FALSE,
    room_sharing_preference VARCHAR(30),
    bio_override            VARCHAR(300),
    share_food              BOOLEAN NOT NULL DEFAULT TRUE,
    share_smoking           BOOLEAN NOT NULL DEFAULT TRUE,
    share_drinking          BOOLEAN NOT NULL DEFAULT TRUE,
    share_cleanliness       BOOLEAN NOT NULL DEFAULT TRUE,
    share_sleep_schedule    BOOLEAN NOT NULL DEFAULT TRUE,
    share_pets              BOOLEAN NOT NULL DEFAULT TRUE,
    share_work_mode         BOOLEAN NOT NULL DEFAULT TRUE,
    share_guest_frequency   BOOLEAN NOT NULL DEFAULT TRUE,
    share_move_in           BOOLEAN NOT NULL DEFAULT TRUE,
    visibility_updated_at   TIMESTAMPTZ,
    version                 BIGINT NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_flatmate_profile_user UNIQUE (user_id),
    CONSTRAINT fk_flatmate_profile_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_flatmate_profile_listing FOREIGN KEY (linked_listing_id) REFERENCES flat_listings (id) ON DELETE SET NULL,
    CONSTRAINT chk_flatmate_intent CHECK (intent IN ('HAS_FLAT', 'NEEDS_ROOM', 'SEARCH_TOGETHER')),
    CONSTRAINT chk_flatmate_visibility CHECK (visibility IN ('HIDDEN', 'VISIBLE')),
    CONSTRAINT chk_flatmate_budget_range CHECK (
        minimum_budget IS NULL OR maximum_budget IS NULL OR minimum_budget <= maximum_budget
    )
);

CREATE TABLE IF NOT EXISTS saved_flatmates (
    id            UUID PRIMARY KEY,
    user_id       UUID NOT NULL,
    saved_user_id UUID NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_saved_flatmates_pair UNIQUE (user_id, saved_user_id),
    CONSTRAINT ck_saved_flatmates_no_self CHECK (user_id <> saved_user_id),
    CONSTRAINT fk_saved_flatmates_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_saved_flatmates_target FOREIGN KEY (saved_user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS connection_requests (
    id           UUID PRIMARY KEY,
    sender_id    UUID NOT NULL,
    receiver_id  UUID NOT NULL,
    user_low_id  UUID NOT NULL,
    user_high_id UUID NOT NULL,
    status       VARCHAR(20) NOT NULL,
    version      BIGINT NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    responded_at TIMESTAMPTZ,
    CONSTRAINT fk_conn_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_conn_receiver FOREIGN KEY (receiver_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_conn_not_self CHECK (sender_id <> receiver_id),
    CONSTRAINT chk_conn_canonical_order CHECK (user_low_id < user_high_id),
    CONSTRAINT chk_conn_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED', 'REMOVED'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_conn_active_pair
    ON connection_requests (user_low_id, user_high_id)
    WHERE status IN ('PENDING', 'ACCEPTED');

CREATE TABLE IF NOT EXISTS user_blocks (
    id              UUID PRIMARY KEY,
    blocker_id      UUID NOT NULL,
    blocked_user_id UUID NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_user_blocks_pair UNIQUE (blocker_id, blocked_user_id),
    CONSTRAINT ck_user_blocks_no_self CHECK (blocker_id <> blocked_user_id),
    CONSTRAINT fk_user_blocks_blocker FOREIGN KEY (blocker_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_blocks_blocked FOREIGN KEY (blocked_user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS user_reports (
    id               UUID PRIMARY KEY,
    reporter_id      UUID NOT NULL,
    reported_user_id UUID NOT NULL,
    reason           VARCHAR(40) NOT NULL,
    description      VARCHAR(500),
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_user_reports_not_self CHECK (reporter_id <> reported_user_id),
    CONSTRAINT chk_user_reports_reason CHECK (reason IN (
        'FAKE_PROFILE', 'SPAM', 'HARASSMENT', 'MISLEADING_INFORMATION', 'INAPPROPRIATE_BEHAVIOUR', 'OTHER'
    )),
    CONSTRAINT chk_user_reports_status CHECK (status IN ('PENDING', 'UNDER_REVIEW', 'RESOLVED', 'DISMISSED')),
    CONSTRAINT fk_user_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_reports_reported FOREIGN KEY (reported_user_id) REFERENCES users (id) ON DELETE CASCADE
);
