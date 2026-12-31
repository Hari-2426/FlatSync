-- =============================================================================
-- FlatSync Authentication & User Account Schema (PostgreSQL)
-- Version: V1
-- All timestamps stored in UTC (TIMESTAMPTZ). Primary keys use UUID.
-- =============================================================================

CREATE TABLE users (
    id                      UUID PRIMARY KEY,
    full_name               VARCHAR(100) NOT NULL,
    email                   VARCHAR(255) NOT NULL,
    password_hash           VARCHAR(255) NOT NULL,
    role                    VARCHAR(20)  NOT NULL DEFAULT 'USER',
    account_status          VARCHAR(30)  NOT NULL DEFAULT 'PENDING_VERIFICATION',
    email_verified          BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at           TIMESTAMPTZ,
    failed_login_attempts   INTEGER      NOT NULL DEFAULT 0,
    locked_until            TIMESTAMPTZ,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT chk_users_account_status CHECK (
        account_status IN ('PENDING_VERIFICATION', 'ACTIVE', 'SUSPENDED', 'DEACTIVATED')
    ),
    CONSTRAINT chk_users_failed_attempts CHECK (failed_login_attempts >= 0)
);

CREATE INDEX idx_users_account_status ON users (account_status);

-- =============================================================================
-- One-Time Passwords (Email Verification & Password Reset)
-- Only HMAC-SHA256 hash of the OTP is stored — never plaintext.
-- =============================================================================
CREATE TABLE otps (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL,
    otp_hash        VARCHAR(128) NOT NULL,
    purpose         VARCHAR(30)  NOT NULL,
    expires_at      TIMESTAMPTZ  NOT NULL,
    attempt_count   INTEGER      NOT NULL DEFAULT 0,
    consumed_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_otps_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_otps_purpose CHECK (
        purpose IN ('EMAIL_VERIFICATION', 'PASSWORD_RESET')
    ),
    CONSTRAINT chk_otps_attempt_count CHECK (attempt_count >= 0)
);

CREATE INDEX idx_otps_user_purpose_active
    ON otps (user_id, purpose, created_at DESC)
    WHERE consumed_at IS NULL;
CREATE INDEX idx_otps_expires_at ON otps (expires_at);

-- =============================================================================
-- Refresh Tokens (Hashed opaque tokens rotated on every refresh)
-- =============================================================================
CREATE TABLE refresh_tokens (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL,
    token_hash      VARCHAR(128) NOT NULL,
    expires_at      TIMESTAMPTZ  NOT NULL,
    revoked_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_user_active
    ON refresh_tokens (user_id)
    WHERE revoked_at IS NULL;
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);

-- =============================================================================
-- Short-Lived Single-Use Password Reset Tokens
-- =============================================================================
CREATE TABLE password_reset_tokens (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL,
    token_hash      VARCHAR(128) NOT NULL,
    expires_at      TIMESTAMPTZ  NOT NULL,
    consumed_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_password_reset_tokens_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_password_reset_tokens_hash UNIQUE (token_hash)
);

CREATE INDEX idx_password_reset_tokens_user_active
    ON password_reset_tokens (user_id)
    WHERE consumed_at IS NULL;
CREATE INDEX idx_password_reset_tokens_expires_at ON password_reset_tokens (expires_at);
