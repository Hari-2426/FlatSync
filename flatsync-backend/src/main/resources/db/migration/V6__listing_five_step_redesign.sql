-- =============================================================================
-- FlatSync Phase 5.1 — 5-Step Listing Wizard Redesign Migration (PostgreSQL)
-- Version: V6
-- Safely migrates existing 7-step draft progress to the simplified 5-step flow:
--   PROPERTY            -> SPACE
--   LOCATION, PRICING   -> LOCATION_RENT
--   AMENITIES, PREFS    -> FEATURES
--   PHOTOS              -> PHOTOS
--   PREVIEW             -> REVIEW
-- Adds title_auto_generated to preserve manually edited listing titles.
-- Zero tables dropped, zero existing listings or images deleted.
-- =============================================================================

ALTER TABLE flat_listing_revisions
    ADD COLUMN IF NOT EXISTS title_auto_generated BOOLEAN NOT NULL DEFAULT TRUE;

-- Existing listings with a title entered during the 7-step flow should preserve it as manual
UPDATE flat_listing_revisions
SET title_auto_generated = FALSE
WHERE listing_title IS NOT NULL AND BTRIM(listing_title) <> '';

-- Temporarily relax step CHECK constraint to allow both old and new values during migration
ALTER TABLE flat_listing_revisions
    DROP CONSTRAINT IF EXISTS chk_flr_step;

UPDATE flat_listing_revisions
SET last_visited_step = CASE last_visited_step
    WHEN 'PROPERTY'    THEN 'SPACE'
    WHEN 'LOCATION'    THEN 'LOCATION_RENT'
    WHEN 'PRICING'     THEN 'LOCATION_RENT'
    WHEN 'AMENITIES'   THEN 'FEATURES'
    WHEN 'PREFERENCES' THEN 'FEATURES'
    WHEN 'PHOTOS'      THEN 'PHOTOS'
    WHEN 'PREVIEW'     THEN 'REVIEW'
    ELSE last_visited_step
END
WHERE last_visited_step IN ('PROPERTY', 'LOCATION', 'PRICING', 'AMENITIES', 'PREFERENCES', 'PHOTOS', 'PREVIEW');

ALTER TABLE flat_listing_revisions
    ALTER COLUMN last_visited_step SET DEFAULT 'SPACE';

ALTER TABLE flat_listing_revisions
    ADD CONSTRAINT chk_flr_step CHECK (
        last_visited_step IN (
            'SPACE', 'LOCATION_RENT', 'FEATURES', 'PHOTOS', 'REVIEW',
            'PROPERTY', 'LOCATION', 'PRICING', 'AMENITIES', 'PREFERENCES', 'PREVIEW'
        )
    );
