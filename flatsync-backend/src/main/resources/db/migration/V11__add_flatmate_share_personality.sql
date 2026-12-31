-- Adds explicit personality visibility flag and helpful indexes for flatmate discovery
ALTER TABLE flatmate_discovery_profiles
    ADD COLUMN IF NOT EXISTS share_personality BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX IF NOT EXISTS idx_fdp_visibility_intent
    ON flatmate_discovery_profiles (visibility, intent);

CREATE INDEX IF NOT EXISTS idx_fdp_preferred_city
    ON flatmate_discovery_profiles (LOWER(preferred_city))
    WHERE visibility = 'VISIBLE';

CREATE INDEX IF NOT EXISTS idx_conn_receiver_status
    ON connection_requests (receiver_id, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_conn_sender_status
    ON connection_requests (sender_id, status, created_at DESC);
