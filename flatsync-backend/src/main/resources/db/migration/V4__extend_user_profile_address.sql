-- =============================================================================
-- FlatSync User Profile Address Extension (PostgreSQL)
-- Version: V4
-- Extends existing user_profiles table with nullable residential address fields.
-- Reuses existing current_city, mobile_number, date_of_birth, and bio columns.
-- =============================================================================

ALTER TABLE user_profiles
    ADD COLUMN address_line_1 VARCHAR(150),
    ADD COLUMN address_line_2 VARCHAR(150),
    ADD COLUMN state          VARCHAR(100),
    ADD COLUMN pin_code       VARCHAR(10),
    ADD COLUMN country        VARCHAR(100);
