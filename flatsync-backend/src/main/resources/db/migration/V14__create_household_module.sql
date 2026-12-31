-- =============================================================================
-- FlatSync Feature 10 — Manage My Flat & Group Compatibility Matching
-- Version: V14
-- Creates household management tables, consent-based admin transfers,
-- and extends notification types/categories/preferences for HOUSEHOLD.
-- =============================================================================

-- 1. HOUSEHOLDS
CREATE TABLE households (
    id                         UUID PRIMARY KEY,
    name                       VARCHAR(120) NOT NULL,
    created_by                 UUID         NOT NULL,
    linked_listing_id          UUID,
    allow_listing_applications BOOLEAN      NOT NULL DEFAULT FALSE,
    city                       VARCHAR(100) NOT NULL,
    locality                   VARCHAR(120) NOT NULL,
    property_type              VARCHAR(30),
    bhk_configuration          VARCHAR(20)  NOT NULL,
    furnishing_status          VARCHAR(30),
    maximum_members            INTEGER      NOT NULL,
    description                VARCHAR(600),
    status                     VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    version                    BIGINT       NOT NULL DEFAULT 0,
    created_at                 TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at                 TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    archived_at                TIMESTAMPTZ,

    CONSTRAINT fk_households_creator FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_households_listing FOREIGN KEY (linked_listing_id)
        REFERENCES flat_listings (id) ON DELETE SET NULL,
    CONSTRAINT chk_households_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT chk_households_max_members CHECK (maximum_members >= 1 AND maximum_members <= 20)
);

CREATE INDEX idx_households_status ON households (status);
CREATE INDEX idx_households_city_locality ON households (LOWER(city), LOWER(locality)) WHERE status = 'ACTIVE';
CREATE UNIQUE INDEX uq_households_active_listing
    ON households (linked_listing_id)
    WHERE status = 'ACTIVE' AND linked_listing_id IS NOT NULL;

-- 2. HOUSEHOLD MEMBERS (historical rows preserved on LEFT/REMOVED)
CREATE TABLE household_members (
    id                UUID PRIMARY KEY,
    household_id      UUID        NOT NULL,
    user_id           UUID        NOT NULL,
    role              VARCHAR(16) NOT NULL,
    membership_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    joined_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    left_at           TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_hm_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_hm_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_hm_role CHECK (role IN ('ADMIN', 'MEMBER')),
    CONSTRAINT chk_hm_status CHECK (membership_status IN ('ACTIVE', 'LEFT', 'REMOVED'))
);

-- One active household per user
CREATE UNIQUE INDEX uq_hm_active_user
    ON household_members (user_id)
    WHERE membership_status = 'ACTIVE';

-- One active admin per household
CREATE UNIQUE INDEX uq_hm_active_admin
    ON household_members (household_id)
    WHERE membership_status = 'ACTIVE' AND role = 'ADMIN';

-- No duplicate active membership in same household
CREATE UNIQUE INDEX uq_hm_active_household_user
    ON household_members (household_id, user_id)
    WHERE membership_status = 'ACTIVE';

CREATE INDEX idx_hm_household_status ON household_members (household_id, membership_status);
CREATE INDEX idx_hm_user_status ON household_members (user_id, membership_status);

-- 3. HOUSEHOLD INVITATIONS (hashes stored, never raw secrets)
CREATE TABLE household_invitations (
    id                    UUID PRIMARY KEY,
    household_id          UUID         NOT NULL,
    created_by            UUID         NOT NULL,
    invited_user_id       UUID,
    invitation_token_hash VARCHAR(128) NOT NULL,
    invitation_code_hash  VARCHAR(128) NOT NULL,
    expires_at            TIMESTAMPTZ  NOT NULL,
    status                VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    maximum_uses          INTEGER      NOT NULL DEFAULT 1,
    used_count            INTEGER      NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    revoked_at            TIMESTAMPTZ,

    CONSTRAINT fk_hi_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_hi_creator FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_hi_invited_user FOREIGN KEY (invited_user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_hi_status CHECK (status IN ('ACTIVE', 'USED', 'REVOKED', 'EXPIRED')),
    CONSTRAINT chk_hi_uses CHECK (maximum_uses >= 1 AND used_count >= 0 AND used_count <= maximum_uses)
);

CREATE UNIQUE INDEX uq_hi_token_hash ON household_invitations (invitation_token_hash);
CREATE UNIQUE INDEX uq_hi_code_hash ON household_invitations (invitation_code_hash);
CREATE INDEX idx_hi_household_status ON household_invitations (household_id, status);
CREATE INDEX idx_hi_invited_user ON household_invitations (invited_user_id, status) WHERE invited_user_id IS NOT NULL;

-- 4. HOUSEHOLD JOIN REQUESTS
CREATE TABLE household_join_requests (
    id            UUID PRIMARY KEY,
    household_id  UUID         NOT NULL,
    applicant_id  UUID         NOT NULL,
    invitation_id UUID,
    message       VARCHAR(500),
    status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    reviewed_by   UUID,
    reviewed_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_hjr_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_hjr_applicant FOREIGN KEY (applicant_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_hjr_invitation FOREIGN KEY (invitation_id)
        REFERENCES household_invitations (id) ON DELETE SET NULL,
    CONSTRAINT fk_hjr_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_hjr_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'EXPIRED'))
);

CREATE UNIQUE INDEX uq_hjr_pending_pair
    ON household_join_requests (household_id, applicant_id)
    WHERE status = 'PENDING';

CREATE INDEX idx_hjr_household_status ON household_join_requests (household_id, status, created_at DESC);
CREATE INDEX idx_hjr_applicant_status ON household_join_requests (applicant_id, status, created_at DESC);

-- 5. HOUSEHOLD RULES
CREATE TABLE household_rules (
    id           UUID PRIMARY KEY,
    household_id UUID         NOT NULL,
    rule_type    VARCHAR(32)  NOT NULL,
    rule_value   VARCHAR(100) NOT NULL,
    description  VARCHAR(400),
    created_by   UUID         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_hr_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_hr_creator FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_hr_type CHECK (
        rule_type IN (
            'SMOKING', 'DRINKING', 'FOOD', 'GUESTS', 'PETS',
            'QUIET_HOURS', 'CLEANLINESS', 'SHARED_RESPONSIBILITIES', 'CUSTOM'
        )
    )
);

CREATE INDEX idx_hr_household ON household_rules (household_id, rule_type);

-- 6. HOUSEHOLD ACTIVITIES (no rejected applicant PII stored)
CREATE TABLE household_activities (
    id            UUID PRIMARY KEY,
    household_id  UUID        NOT NULL,
    actor_id      UUID,
    activity_type VARCHAR(48) NOT NULL,
    reference_id  UUID,
    metadata      JSONB       NOT NULL DEFAULT '{}'::jsonb,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_ha_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_ha_actor FOREIGN KEY (actor_id)
        REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_ha_household_created ON household_activities (household_id, created_at DESC, id DESC);

-- 7. CONSENT-BASED ADMIN TRANSFERS
CREATE TABLE household_admin_transfers (
    id            UUID PRIMARY KEY,
    household_id  UUID        NOT NULL,
    from_admin_id UUID        NOT NULL,
    to_member_id  UUID        NOT NULL,
    status        VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    expires_at    TIMESTAMPTZ NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    responded_at  TIMESTAMPTZ,

    CONSTRAINT fk_hat_household FOREIGN KEY (household_id)
        REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_hat_from FOREIGN KEY (from_admin_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_hat_to FOREIGN KEY (to_member_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_hat_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED', 'EXPIRED'))
);

CREATE UNIQUE INDEX uq_hat_pending_household
    ON household_admin_transfers (household_id)
    WHERE status = 'PENDING';

-- 8. EXTEND NOTIFICATIONS FOR HOUSEHOLD EVENTS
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
            'HOUSEHOLD_ADMIN_TRANSFERRED'
        )
    ),
    ADD CONSTRAINT chk_notifications_category CHECK (
        notification_category IN (
            'MESSAGES',
            'CONNECTIONS',
            'PROPERTIES',
            'ENQUIRIES',
            'HOUSEHOLD',
            'SYSTEM'
        )
    );

ALTER TABLE notification_preferences
    ADD COLUMN IF NOT EXISTS household_notifications BOOLEAN NOT NULL DEFAULT TRUE;
