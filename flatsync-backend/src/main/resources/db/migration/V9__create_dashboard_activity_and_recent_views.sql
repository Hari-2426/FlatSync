-- ============================================================================
-- FlatSync Flyway V9: Dashboard Activity Timeline & Recently Viewed Listings
-- Preserves all existing tables and migrations (V1-V8).
-- ============================================================================

CREATE TABLE IF NOT EXISTS recently_viewed_listings (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL,
    listing_id      UUID NOT NULL,
    first_viewed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_viewed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_rvl_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_rvl_listing FOREIGN KEY (listing_id) REFERENCES flat_listings (id) ON DELETE CASCADE,
    CONSTRAINT uq_rvl_user_listing UNIQUE (user_id, listing_id)
);

CREATE INDEX IF NOT EXISTS idx_rvl_user_last_viewed
    ON recently_viewed_listings (user_id, last_viewed_at DESC);

CREATE INDEX IF NOT EXISTS idx_rvl_listing_id
    ON recently_viewed_listings (listing_id);

CREATE TABLE IF NOT EXISTS user_activities (
    id             UUID PRIMARY KEY,
    user_id        UUID NOT NULL,
    activity_type  VARCHAR(40) NOT NULL,
    reference_id   UUID,
    reference_type VARCHAR(30),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_user_activities_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_user_activities_user_time
    ON user_activities (user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_user_activities_ref
    ON user_activities (reference_id, activity_type);

-- Idempotent backfill from real historical listing status transitions (excluding REMOVED)
INSERT INTO user_activities (id, user_id, activity_type, reference_id, reference_type, created_at)
SELECT
    gen_random_uuid(),
    h.changed_by,
    CASE
        WHEN h.new_status = 'DRAFT' AND h.previous_status IS NULL THEN 'LISTING_DRAFT_CREATED'
        WHEN h.new_status = 'ACTIVE' AND h.previous_status = 'PAUSED' THEN 'LISTING_RESUMED'
        WHEN h.new_status = 'ACTIVE' THEN 'LISTING_PUBLISHED'
        WHEN h.new_status = 'PAUSED' THEN 'LISTING_PAUSED'
        WHEN h.new_status = 'OCCUPIED' THEN 'LISTING_OCCUPIED'
        WHEN h.new_status = 'EXPIRED' THEN 'LISTING_EXPIRED'
        ELSE NULL
    END AS activity_type,
    h.listing_id,
    'LISTING',
    h.changed_at
FROM flat_listing_status_history h
WHERE h.changed_by IS NOT NULL
  AND h.new_status IN ('DRAFT', 'ACTIVE', 'PAUSED', 'OCCUPIED', 'EXPIRED')
  AND NOT (h.new_status = 'DRAFT' AND h.previous_status IS NOT NULL)
  AND NOT EXISTS (
      SELECT 1 FROM user_activities ua
      WHERE ua.user_id = h.changed_by
        AND ua.reference_id = h.listing_id
        AND ua.created_at = h.changed_at
  );

-- Backfill EMAIL_VERIFIED for already-verified active accounts
INSERT INTO user_activities (id, user_id, activity_type, reference_id, reference_type, created_at)
SELECT
    gen_random_uuid(),
    u.id,
    'EMAIL_VERIFIED',
    u.id,
    'USER',
    u.created_at
FROM users u
WHERE u.email_verified = TRUE
  AND NOT EXISTS (
      SELECT 1 FROM user_activities ua
      WHERE ua.user_id = u.id
        AND ua.activity_type = 'EMAIL_VERIFIED'
  );
