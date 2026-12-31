-- =============================================================================
-- FlatSync Feature 6 — Property Discovery & Saved Listings (PostgreSQL)
-- Version: V7
-- Creates:
--   - saved_listings table with UNIQUE(user_id, listing_id) & foreign keys
--   - Targeted discovery indexes for active published listings & filtering
-- Does NOT modify V1-V6 or drop/alter existing user/listing data.
-- =============================================================================

CREATE TABLE IF NOT EXISTS saved_listings (
    id         UUID        PRIMARY KEY,
    user_id    UUID        NOT NULL,
    listing_id UUID        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_saved_listings_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_saved_listings_listing FOREIGN KEY (listing_id)
        REFERENCES flat_listings (id) ON DELETE CASCADE,
    CONSTRAINT uq_saved_listings_user_listing UNIQUE (user_id, listing_id)
);

CREATE INDEX IF NOT EXISTS idx_saved_listings_user_created
    ON saved_listings (user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_saved_listings_listing_id
    ON saved_listings (listing_id);

-- Partial index for active published listings sorted by newest publication
CREATE INDEX IF NOT EXISTS idx_flat_listings_active_published
    ON flat_listings (published_at DESC, id)
    WHERE status = 'ACTIVE' AND published_revision_id IS NOT NULL;

-- Filter-friendly indexes on published revision attributes
CREATE INDEX IF NOT EXISTS idx_flr_type_bhk_furn
    ON flat_listing_revisions (listing_type, bhk_configuration, furnishing_status);

CREATE INDEX IF NOT EXISTS idx_flr_available
    ON flat_listing_revisions (available_immediately, available_from);

-- Case-insensitive city/locality index for discovery search
CREATE INDEX IF NOT EXISTS idx_fll_lower_city_loc
    ON flat_listing_locations (LOWER(city), LOWER(locality));
