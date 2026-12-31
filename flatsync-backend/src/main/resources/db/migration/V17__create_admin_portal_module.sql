-- =============================================================================
-- FlatSync Feature 14 — Administration Portal, Super Admin RBAC, Moderation,
-- Announcements, Audit Logs & Platform Settings (PostgreSQL / Neon)
-- Version: V17 (strictly additive; preserves all existing user/app records)
-- =============================================================================

-- 1. Extend users table for platform roles, admin statuses & password lifecycle
ALTER TABLE users DROP CONSTRAINT IF EXISTS chk_users_role;
ALTER TABLE users ADD CONSTRAINT chk_users_role
    CHECK (role IN ('USER', 'ADMIN', 'SUPER_ADMIN'));

ALTER TABLE users DROP CONSTRAINT IF EXISTS chk_users_account_status;
ALTER TABLE users ADD CONSTRAINT chk_users_account_status
    CHECK (account_status IN ('PENDING_VERIFICATION', 'PENDING_ACTIVATION', 'ACTIVE', 'SUSPENDED', 'DEACTIVATED'));

-- Enforce single-Super-Admin model at the database level
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_single_super_admin
    ON users (role)
    WHERE role = 'SUPER_ADMIN';

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS password_changed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS suspended_until TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS suspension_reason VARCHAR(500),
    ADD COLUMN IF NOT EXISTS deactivated_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS created_by_admin_id UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_users_created_by_admin') THEN
        ALTER TABLE users ADD CONSTRAINT fk_users_created_by_admin
            FOREIGN KEY (created_by_admin_id) REFERENCES users (id) ON DELETE SET NULL;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_users_role ON users (role);
CREATE INDEX IF NOT EXISTS idx_users_suspended_until ON users (suspended_until) WHERE suspended_until IS NOT NULL;

-- 2. Extend otps table CHECK constraint for separated admin OTP purposes
ALTER TABLE otps DROP CONSTRAINT IF EXISTS chk_otps_purpose;
ALTER TABLE otps ADD CONSTRAINT chk_otps_purpose CHECK (
    purpose IN (
        'EMAIL_VERIFICATION',
        'PASSWORD_RESET',
        'ADMIN_LOGIN_OTP',
        'ADMIN_PASSWORD_RESET',
        'ADMIN_CHANGE_PASSWORD',
        'ADMIN_ACTIVATION_VERIFY'
    )
);

-- 3. Add separate moderation restriction columns to flat_listings (preserves listing lifecycle statuses)
ALTER TABLE flat_listings
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(24) NOT NULL DEFAULT 'CLEAR',
    ADD COLUMN IF NOT EXISTS moderation_reason VARCHAR(500),
    ADD COLUMN IF NOT EXISTS moderated_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS moderated_by UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_flat_listings_moderation_status') THEN
        ALTER TABLE flat_listings ADD CONSTRAINT chk_flat_listings_moderation_status
            CHECK (moderation_status IN ('CLEAR', 'HIDDEN', 'REMOVED'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_flat_listings_moderated_by') THEN
        ALTER TABLE flat_listings ADD CONSTRAINT fk_flat_listings_moderated_by
            FOREIGN KEY (moderated_by) REFERENCES users (id) ON DELETE SET NULL;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_flat_listings_moderation_status ON flat_listings (moderation_status);

-- 4. Extend existing user_reports table additively (no duplicate reporting system)
ALTER TABLE user_reports DROP CONSTRAINT IF EXISTS chk_user_reports_reason;
ALTER TABLE user_reports ADD CONSTRAINT chk_user_reports_reason CHECK (
    reason IN (
        'FAKE_PROFILE',
        'FAKE_PROPERTY_LISTING',
        'SPAM',
        'HARASSMENT',
        'MISLEADING_INFORMATION',
        'INAPPROPRIATE_BEHAVIOUR',
        'SUSPICIOUS_PAYMENT_REQUEST',
        'IMPERSONATION',
        'OTHER'
    )
);

ALTER TABLE user_reports
    ADD COLUMN IF NOT EXISTS target_type VARCHAR(30) NOT NULL DEFAULT 'USER',
    ADD COLUMN IF NOT EXISTS target_id UUID,
    ADD COLUMN IF NOT EXISTS priority VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    ADD COLUMN IF NOT EXISTS assigned_admin_id UUID,
    ADD COLUMN IF NOT EXISTS resolution_note VARCHAR(1000),
    ADD COLUMN IF NOT EXISTS resolved_by UUID,
    ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

UPDATE user_reports SET target_id = reported_user_id WHERE target_id IS NULL;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_user_reports_target_type') THEN
        ALTER TABLE user_reports ADD CONSTRAINT chk_user_reports_target_type
            CHECK (target_type IN ('USER', 'FLATMATE_PROFILE', 'PROPERTY_LISTING', 'HOUSEHOLD', 'MESSAGE'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_user_reports_priority') THEN
        ALTER TABLE user_reports ADD CONSTRAINT chk_user_reports_priority
            CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_user_reports_assigned_admin') THEN
        ALTER TABLE user_reports ADD CONSTRAINT fk_user_reports_assigned_admin
            FOREIGN KEY (assigned_admin_id) REFERENCES users (id) ON DELETE SET NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_user_reports_resolved_by') THEN
        ALTER TABLE user_reports ADD CONSTRAINT fk_user_reports_resolved_by
            FOREIGN KEY (resolved_by) REFERENCES users (id) ON DELETE SET NULL;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_user_reports_status_priority ON user_reports (status, priority, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_user_reports_target ON user_reports (target_type, target_id);
CREATE INDEX IF NOT EXISTS idx_user_reports_assigned_admin ON user_reports (assigned_admin_id);

-- 5. Administrator Invitations (single-use SHA-256 hashed activation links)
CREATE TABLE IF NOT EXISTS admin_invitations (
    id                UUID PRIMARY KEY,
    administrator_id  UUID         NOT NULL,
    invited_by        UUID         NOT NULL,
    token_hash        VARCHAR(128) NOT NULL,
    status            VARCHAR(24)  NOT NULL DEFAULT 'PENDING',
    expires_at        TIMESTAMPTZ  NOT NULL,
    consumed_at       TIMESTAMPTZ,
    revoked_at        TIMESTAMPTZ,
    delivery_failed   BOOLEAN      NOT NULL DEFAULT FALSE,
    delivery_error    VARCHAR(300),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_admin_invitations_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_admin_invitations_admin FOREIGN KEY (administrator_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_admin_invitations_inviter FOREIGN KEY (invited_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_admin_invitations_status CHECK (
        status IN ('PENDING', 'CONSUMED', 'REVOKED', 'EXPIRED')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_admin_invitations_one_pending
    ON admin_invitations (administrator_id)
    WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_admin_invitations_expires_at ON admin_invitations (expires_at);

-- 6. Administrator Server-Managed Sessions (isolated from normal user sessions)
CREATE TABLE IF NOT EXISTS admin_sessions (
    id                UUID PRIMARY KEY,
    administrator_id  UUID         NOT NULL,
    session_hash      VARCHAR(128) NOT NULL,
    token_version     BIGINT       NOT NULL DEFAULT 1,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    last_seen_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    expires_at        TIMESTAMPTZ  NOT NULL,
    revoked_at        TIMESTAMPTZ,
    revocation_reason VARCHAR(120),

    CONSTRAINT uq_admin_sessions_hash UNIQUE (session_hash),
    CONSTRAINT fk_admin_sessions_admin FOREIGN KEY (administrator_id)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_admin_sessions_admin_active
    ON admin_sessions (administrator_id)
    WHERE revoked_at IS NULL;

-- 7. Administrator Refresh Tokens (rotated & bound to admin_sessions)
CREATE TABLE IF NOT EXISTS admin_refresh_tokens (
    id                UUID PRIMARY KEY,
    administrator_id  UUID         NOT NULL,
    session_id        UUID         NOT NULL,
    token_hash        VARCHAR(128) NOT NULL,
    expires_at        TIMESTAMPTZ  NOT NULL,
    revoked_at        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_admin_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_admin_refresh_admin FOREIGN KEY (administrator_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_admin_refresh_session FOREIGN KEY (session_id)
        REFERENCES admin_sessions (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_admin_refresh_admin_active
    ON admin_refresh_tokens (administrator_id)
    WHERE revoked_at IS NULL;

-- 8. Administrator Password Reset Tokens (isolated from user reset tokens)
CREATE TABLE IF NOT EXISTS admin_password_reset_tokens (
    id                UUID PRIMARY KEY,
    administrator_id  UUID         NOT NULL,
    token_hash        VARCHAR(128) NOT NULL,
    expires_at        TIMESTAMPTZ  NOT NULL,
    consumed_at       TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_admin_pwd_reset_hash UNIQUE (token_hash),
    CONSTRAINT fk_admin_pwd_reset_admin FOREIGN KEY (administrator_id)
        REFERENCES users (id) ON DELETE CASCADE
);

-- 9. Moderation Actions (auditable history with explicit reversal support)
CREATE TABLE IF NOT EXISTS moderation_actions (
    id                UUID PRIMARY KEY,
    administrator_id  UUID         NOT NULL,
    target_type       VARCHAR(30)  NOT NULL,
    target_id         UUID         NOT NULL,
    report_id         UUID,
    action_type       VARCHAR(40)  NOT NULL,
    reason            VARCHAR(500) NOT NULL,
    internal_note     VARCHAR(1000),
    starts_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    expires_at        TIMESTAMPTZ,
    status            VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    reversed_at       TIMESTAMPTZ,
    reversed_by       UUID,

    CONSTRAINT fk_mod_actions_admin FOREIGN KEY (administrator_id)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_mod_actions_report FOREIGN KEY (report_id)
        REFERENCES user_reports (id) ON DELETE SET NULL,
    CONSTRAINT fk_mod_actions_reversed_by FOREIGN KEY (reversed_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_mod_actions_status CHECK (status IN ('ACTIVE', 'EXPIRED', 'REVERSED'))
);

CREATE INDEX IF NOT EXISTS idx_mod_actions_target ON moderation_actions (target_type, target_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_mod_actions_admin ON moderation_actions (administrator_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_mod_actions_expires ON moderation_actions (expires_at) WHERE status = 'ACTIVE' AND expires_at IS NOT NULL;

-- 10. Moderation Cases (investigation tracking tied to user_reports)
CREATE TABLE IF NOT EXISTS moderation_cases (
    id                UUID PRIMARY KEY,
    report_id         UUID         NOT NULL,
    target_type       VARCHAR(30)  NOT NULL,
    target_id         UUID         NOT NULL,
    assigned_admin_id UUID,
    priority          VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',
    status            VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    internal_notes    VARCHAR(2000),
    resolution        VARCHAR(1000),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    resolved_at       TIMESTAMPTZ,
    version           BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT uq_mod_cases_report UNIQUE (report_id),
    CONSTRAINT fk_mod_cases_report FOREIGN KEY (report_id)
        REFERENCES user_reports (id) ON DELETE CASCADE,
    CONSTRAINT fk_mod_cases_admin FOREIGN KEY (assigned_admin_id)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_mod_cases_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT chk_mod_cases_status CHECK (status IN ('OPEN', 'UNDER_REVIEW', 'RESOLVED', 'DISMISSED'))
);

CREATE INDEX IF NOT EXISTS idx_mod_cases_status_priority ON moderation_cases (status, priority, created_at DESC);

-- 11. Platform Announcements & Recipients
CREATE TABLE IF NOT EXISTS announcements (
    id                UUID PRIMARY KEY,
    title             VARCHAR(160) NOT NULL,
    content           VARCHAR(2000) NOT NULL,
    audience_type     VARCHAR(40)  NOT NULL,
    audience_cities   VARCHAR(500),
    priority          VARCHAR(16)  NOT NULL DEFAULT 'NORMAL',
    status            VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    estimated_count   INTEGER      NOT NULL DEFAULT 0,
    delivered_count   INTEGER      NOT NULL DEFAULT 0,
    failed_count      INTEGER      NOT NULL DEFAULT 0,
    created_by        UUID         NOT NULL,
    published_at      TIMESTAMPTZ,
    expires_at        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version           BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT fk_announcements_creator FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_announcements_audience CHECK (audience_type IN (
        'ALL_USERS', 'FINDING_FLAT', 'FINDING_FLATMATE', 'PROPERTY_OWNERS', 'HOUSEHOLD_MEMBERS', 'SELECTED_CITIES'
    )),
    CONSTRAINT chk_announcements_priority CHECK (priority IN ('NORMAL', 'IMPORTANT', 'URGENT')),
    CONSTRAINT chk_announcements_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'EXPIRED', 'ARCHIVED'))
);

CREATE INDEX IF NOT EXISTS idx_announcements_status_created ON announcements (status, created_at DESC);

CREATE TABLE IF NOT EXISTS announcement_recipients (
    id                UUID PRIMARY KEY,
    announcement_id   UUID         NOT NULL,
    recipient_id      UUID         NOT NULL,
    delivery_status   VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    delivered_at      TIMESTAMPTZ,
    read_at           TIMESTAMPTZ,

    CONSTRAINT uq_announcement_recipient UNIQUE (announcement_id, recipient_id),
    CONSTRAINT fk_ann_rec_announcement FOREIGN KEY (announcement_id)
        REFERENCES announcements (id) ON DELETE CASCADE,
    CONSTRAINT fk_ann_rec_user FOREIGN KEY (recipient_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_ann_rec_status CHECK (delivery_status IN ('PENDING', 'DELIVERED', 'SKIPPED', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_ann_rec_announcement ON announcement_recipients (announcement_id, delivery_status);

-- 12. Append-Only Administrative Audit Logs (never stores secrets, passwords, OTPs or JWTs)
CREATE TABLE IF NOT EXISTS admin_audit_logs (
    id                UUID PRIMARY KEY,
    administrator_id  UUID,
    action_type       VARCHAR(64)  NOT NULL,
    target_type       VARCHAR(40),
    target_id         UUID,
    before_snapshot   JSONB,
    after_snapshot    JSONB,
    reason            VARCHAR(500),
    outcome           VARCHAR(20)  NOT NULL DEFAULT 'SUCCESS',
    correlation_id    VARCHAR(64),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_audit_logs_admin FOREIGN KEY (administrator_id)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_audit_logs_outcome CHECK (outcome IN ('SUCCESS', 'FAILURE', 'DENIED'))
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_created ON admin_audit_logs (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_logs_admin ON admin_audit_logs (administrator_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_logs_action ON admin_audit_logs (action_type, created_at DESC);

-- 13. Platform Settings (allowlisted safe non-secret operational controls)
CREATE TABLE IF NOT EXISTS platform_settings (
    id                UUID PRIMARY KEY,
    setting_key       VARCHAR(80)  NOT NULL,
    setting_value     VARCHAR(255) NOT NULL,
    value_type        VARCHAR(20)  NOT NULL DEFAULT 'BOOLEAN',
    description       VARCHAR(300),
    updated_by        UUID,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version           BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT uq_platform_settings_key UNIQUE (setting_key),
    CONSTRAINT fk_platform_settings_admin FOREIGN KEY (updated_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_platform_settings_type CHECK (value_type IN ('BOOLEAN', 'INTEGER', 'STRING'))
);

INSERT INTO platform_settings (id, setting_key, setting_value, value_type, description)
VALUES
    ('11111111-1111-4111-8111-000000000001', 'maintenance_mode', 'false', 'BOOLEAN', 'Temporarily restrict normal platform traffic while keeping Super Admin access available.'),
    ('11111111-1111-4111-8111-000000000002', 'user_registration_enabled', 'true', 'BOOLEAN', 'Allow new normal user account registrations.'),
    ('11111111-1111-4111-8111-000000000003', 'property_submission_enabled', 'true', 'BOOLEAN', 'Allow users to publish new property listings.'),
    ('11111111-1111-4111-8111-000000000004', 'admin_invitation_expiry_hours', '24', 'INTEGER', 'Validity duration in hours for administrator invitation links (1-168).'),
    ('11111111-1111-4111-8111-000000000005', 'default_suspension_days', '7', 'INTEGER', 'Default duration in days for temporary user suspensions (1-365).'),
    ('11111111-1111-4111-8111-000000000006', 'default_announcement_expiry_days', '30', 'INTEGER', 'Default expiration window in days for newly drafted announcements (1-365).')
ON CONFLICT (setting_key) DO NOTHING;

-- 14. Isolated Administrator Notifications (never mixed with normal user notifications)
CREATE TABLE IF NOT EXISTS admin_notifications (
    id                UUID PRIMARY KEY,
    administrator_id  UUID         NOT NULL,
    type              VARCHAR(50)  NOT NULL,
    title             VARCHAR(160) NOT NULL,
    message           VARCHAR(500) NOT NULL,
    reference_type    VARCHAR(40),
    reference_id      UUID,
    is_read           BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at           TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_admin_notif_admin FOREIGN KEY (administrator_id)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_admin_notif_admin_created ON admin_notifications (administrator_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_admin_notif_unread ON admin_notifications (administrator_id) WHERE is_read = FALSE;
