-- =============================================================================
-- FlatSync Server-Managed Authentication Sessions (PostgreSQL)
-- Version: V2
-- Separates idempotent session restoration (browser reloads, multi-tab opens,
-- aborted requests) from strict single-use refresh token rotation.
-- =============================================================================

CREATE TABLE auth_sessions (
    id                  UUID PRIMARY KEY,
    user_id             UUID         NOT NULL,
    session_token_hash  VARCHAR(128) NOT NULL,
    expires_at          TIMESTAMPTZ  NOT NULL,
    revoked_at          TIMESTAMPTZ,
    last_seen_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_auth_sessions_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_auth_sessions_hash UNIQUE (session_token_hash)
);

CREATE INDEX idx_auth_sessions_user_active
    ON auth_sessions (user_id)
    WHERE revoked_at IS NULL;
CREATE INDEX idx_auth_sessions_expires_at ON auth_sessions (expires_at);
