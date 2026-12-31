-- =============================================================================
-- FlatSync — Intelligent Location Management Module (PostgreSQL)
-- Version: V8
-- Creates:
--   - cities: authoritative Indian city/town reference catalog (with aliases)
--   - user_search_locations: per-user selected search location & recent history
--     (kept strictly separate from user_profiles.current_city and discovery_preferences)
-- Safely normalizes known city aliases on existing flat_listing_locations rows.
-- =============================================================================

CREATE TABLE IF NOT EXISTS cities (
    id                 UUID         PRIMARY KEY,
    canonical_name     VARCHAR(100) NOT NULL,
    state_name         VARCHAR(100) NOT NULL,
    is_union_territory BOOLEAN      NOT NULL DEFAULT FALSE,
    aliases            VARCHAR(255),
    popular            BOOLEAN      NOT NULL DEFAULT FALSE,
    display_order      INTEGER      NOT NULL DEFAULT 100
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_cities_name_state
    ON cities (LOWER(canonical_name), LOWER(state_name));

CREATE INDEX IF NOT EXISTS idx_cities_lower_name
    ON cities (LOWER(canonical_name));

CREATE INDEX IF NOT EXISTS idx_cities_popular
    ON cities (popular, display_order);

CREATE TABLE IF NOT EXISTS user_search_locations (
    id                   UUID         PRIMARY KEY,
    user_id              UUID         NOT NULL,
    city_name            VARCHAR(100),
    state_name           VARCHAR(100),
    locality_name        VARCHAR(120),
    location_mode        VARCHAR(20)  NOT NULL DEFAULT 'CITY',
    location_source      VARCHAR(30)  NOT NULL DEFAULT 'MANUAL',
    is_current_selection BOOLEAN      NOT NULL DEFAULT FALSE,
    selected_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_user_search_loc_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_user_search_loc_mode CHECK (
        location_mode IN ('CITY', 'ALL_CITIES')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_user_current_search_loc
    ON user_search_locations (user_id)
    WHERE is_current_selection = TRUE;

CREATE INDEX IF NOT EXISTS idx_user_search_loc_recent
    ON user_search_locations (user_id, selected_at DESC);

-- Normalize known aliases on existing listing locations without altering other data
UPDATE flat_listing_locations SET city = 'Bengaluru' WHERE LOWER(TRIM(city)) IN ('bangalore', 'blr');
UPDATE flat_listing_locations SET city = 'Gurugram'  WHERE LOWER(TRIM(city)) = 'gurgaon';
UPDATE flat_listing_locations SET city = 'Mumbai'    WHERE LOWER(TRIM(city)) = 'bombay';
UPDATE flat_listing_locations SET city = 'Chennai'   WHERE LOWER(TRIM(city)) = 'madras';
UPDATE flat_listing_locations SET city = 'Kolkata'   WHERE LOWER(TRIM(city)) = 'calcutta';
UPDATE flat_listing_locations SET city = 'Pune'      WHERE LOWER(TRIM(city)) = 'poona';
UPDATE flat_listing_locations SET city = 'Visakhapatnam' WHERE LOWER(TRIM(city)) = 'vizag';
UPDATE flat_listing_locations SET city = 'Kochi'     WHERE LOWER(TRIM(city)) = 'cochin';

-- Seed authoritative Indian cities & towns across all states and union territories
INSERT INTO cities (id, canonical_name, state_name, is_union_territory, aliases, popular, display_order) VALUES
    -- Top popular cities
    ('c0000000-0000-4000-8000-000000000001', 'Hyderabad', 'Telangana', FALSE, 'hyd|secunderabad', TRUE, 1),
    ('c0000000-0000-4000-8000-000000000002', 'Bengaluru', 'Karnataka', FALSE, 'bangalore|blr', TRUE, 2),
    ('c0000000-0000-4000-8000-000000000003', 'Chennai', 'Tamil Nadu', FALSE, 'madras', TRUE, 3),
    ('c0000000-0000-4000-8000-000000000004', 'Pune', 'Maharashtra', FALSE, 'poona', TRUE, 4),
    ('c0000000-0000-4000-8000-000000000005', 'Mumbai', 'Maharashtra', FALSE, 'bombay', TRUE, 5),
    ('c0000000-0000-4000-8000-000000000006', 'Delhi', 'Delhi', TRUE, 'new delhi|delhi ncr', TRUE, 6),
    ('c0000000-0000-4000-8000-000000000007', 'Gurugram', 'Haryana', FALSE, 'gurgaon', TRUE, 7),
    ('c0000000-0000-4000-8000-000000000008', 'Noida', 'Uttar Pradesh', FALSE, 'greater noida', TRUE, 8),
    ('c0000000-0000-4000-8000-000000000009', 'Visakhapatnam', 'Andhra Pradesh', FALSE, 'vizag|waltair', TRUE, 9),
    ('c0000000-0000-4000-8000-000000000010', 'Vijayawada', 'Andhra Pradesh', FALSE, 'bezawada', TRUE, 10),

    -- Andhra Pradesh
    ('c0000000-0000-4000-8000-000000000011', 'Kurnool', 'Andhra Pradesh', FALSE, NULL, FALSE, 20),
    ('c0000000-0000-4000-8000-000000000012', 'Nandyal', 'Andhra Pradesh', FALSE, NULL, FALSE, 21),
    ('c0000000-0000-4000-8000-000000000013', 'Tirupati', 'Andhra Pradesh', FALSE, NULL, FALSE, 22),
    ('c0000000-0000-4000-8000-000000000014', 'Nellore', 'Andhra Pradesh', FALSE, NULL, FALSE, 23),
    ('c0000000-0000-4000-8000-000000000015', 'Guntur', 'Andhra Pradesh', FALSE, NULL, FALSE, 24),
    ('c0000000-0000-4000-8000-000000000016', 'Rajahmundry', 'Andhra Pradesh', FALSE, 'rajamahendravaram', FALSE, 25),
    ('c0000000-0000-4000-8000-000000000017', 'Kakinada', 'Andhra Pradesh', FALSE, NULL, FALSE, 26),
    ('c0000000-0000-4000-8000-000000000018', 'Anantapur', 'Andhra Pradesh', FALSE, 'ananthapuramu', FALSE, 27),
    ('c0000000-0000-4000-8000-000000000019', 'Kadapa', 'Andhra Pradesh', FALSE, 'cuddapah', FALSE, 28),
    ('c0000000-0000-4000-8000-000000000020', 'Ongole', 'Andhra Pradesh', FALSE, NULL, FALSE, 29),
    ('c0000000-0000-4000-8000-000000000021', 'Eluru', 'Andhra Pradesh', FALSE, NULL, FALSE, 30),
    ('c0000000-0000-4000-8000-000000000022', 'Chittoor', 'Andhra Pradesh', FALSE, NULL, FALSE, 31),
    ('c0000000-0000-4000-8000-000000000023', 'Srikakulam', 'Andhra Pradesh', FALSE, NULL, FALSE, 32),
    ('c0000000-0000-4000-8000-000000000024', 'Vizianagaram', 'Andhra Pradesh', FALSE, NULL, FALSE, 33),
    ('c0000000-0000-4000-8000-000000000025', 'Machilipatnam', 'Andhra Pradesh', FALSE, NULL, FALSE, 34),

    -- Telangana
    ('c0000000-0000-4000-8000-000000000026', 'Warangal', 'Telangana', FALSE, 'hanamkonda', FALSE, 35),
    ('c0000000-0000-4000-8000-000000000027', 'Karimnagar', 'Telangana', FALSE, NULL, FALSE, 36),
    ('c0000000-0000-4000-8000-000000000028', 'Nizamabad', 'Telangana', FALSE, NULL, FALSE, 37),
    ('c0000000-0000-4000-8000-000000000029', 'Khammam', 'Telangana', FALSE, NULL, FALSE, 38),
    ('c0000000-0000-4000-8000-000000000030', 'Mahbubnagar', 'Telangana', FALSE, NULL, FALSE, 39),
    ('c0000000-0000-4000-8000-000000000031', 'Nalgonda', 'Telangana', FALSE, NULL, FALSE, 40),
    ('c0000000-0000-4000-8000-000000000032', 'Adilabad', 'Telangana', FALSE, NULL, FALSE, 41),

    -- Karnataka
    ('c0000000-0000-4000-8000-000000000033', 'Mysuru', 'Karnataka', FALSE, 'mysore', FALSE, 42),
    ('c0000000-0000-4000-8000-000000000034', 'Mangaluru', 'Karnataka', FALSE, 'mangalore', FALSE, 43),
    ('c0000000-0000-4000-8000-000000000035', 'Hubballi', 'Karnataka', FALSE, 'hubli|dharwad', FALSE, 44),
    ('c0000000-0000-4000-8000-000000000036', 'Belagavi', 'Karnataka', FALSE, 'belgaum', FALSE, 45),
    ('c0000000-0000-4000-8000-000000000037', 'Kalaburagi', 'Karnataka', FALSE, 'gulbarga', FALSE, 46),
    ('c0000000-0000-4000-8000-000000000038', 'Davanagere', 'Karnataka', FALSE, NULL, FALSE, 47),
    ('c0000000-0000-4000-8000-000000000039', 'Shivamogga', 'Karnataka', FALSE, 'shimoga', FALSE, 48),
    ('c0000000-0000-4000-8000-000000000040', 'Tumakuru', 'Karnataka', FALSE, 'tumkur', FALSE, 49),
    ('c0000000-0000-4000-8000-000000000041', 'Udupi', 'Karnataka', FALSE, 'manipal', FALSE, 50),

    -- Tamil Nadu
    ('c0000000-0000-4000-8000-000000000042', 'Coimbatore', 'Tamil Nadu', FALSE, 'kovai', FALSE, 51),
    ('c0000000-0000-4000-8000-000000000043', 'Madurai', 'Tamil Nadu', FALSE, NULL, FALSE, 52),
    ('c0000000-0000-4000-8000-000000000044', 'Tiruchirappalli', 'Tamil Nadu', FALSE, 'trichy', FALSE, 53),
    ('c0000000-0000-4000-8000-000000000045', 'Salem', 'Tamil Nadu', FALSE, NULL, FALSE, 54),
    ('c0000000-0000-4000-8000-000000000046', 'Tirunelveli', 'Tamil Nadu', FALSE, NULL, FALSE, 55),
    ('c0000000-0000-4000-8000-000000000047', 'Vellore', 'Tamil Nadu', FALSE, NULL, FALSE, 56),
    ('c0000000-0000-4000-8000-000000000048', 'Erode', 'Tamil Nadu', FALSE, NULL, FALSE, 57),

    -- Kerala
    ('c0000000-0000-4000-8000-000000000049', 'Kochi', 'Kerala', FALSE, 'cochin|ernakulam', FALSE, 58),
    ('c0000000-0000-4000-8000-000000000050', 'Thiruvananthapuram', 'Kerala', FALSE, 'trivandrum', FALSE, 59),
    ('c0000000-0000-4000-8000-000000000051', 'Kozhikode', 'Kerala', FALSE, 'calicut', FALSE, 60),
    ('c0000000-0000-4000-8000-000000000052', 'Thrissur', 'Kerala', FALSE, 'trichur', FALSE, 61),
    ('c0000000-0000-4000-8000-000000000053', 'Kollam', 'Kerala', FALSE, 'quilon', FALSE, 62),

    -- Maharashtra
    ('c0000000-0000-4000-8000-000000000054', 'Thane', 'Maharashtra', FALSE, NULL, FALSE, 63),
    ('c0000000-0000-4000-8000-000000000055', 'Navi Mumbai', 'Maharashtra', FALSE, NULL, FALSE, 64),
    ('c0000000-0000-4000-8000-000000000056', 'Nagpur', 'Maharashtra', FALSE, NULL, FALSE, 65),
    ('c0000000-0000-4000-8000-000000000057', 'Nashik', 'Maharashtra', FALSE, 'nasik', FALSE, 66),
    ('c0000000-0000-4000-8000-000000000058', 'Chhatrapati Sambhajinagar', 'Maharashtra', FALSE, 'aurangabad', FALSE, 67),
    ('c0000000-0000-4000-8000-000000000059', 'Kolhapur', 'Maharashtra', FALSE, NULL, FALSE, 68),
    ('c0000000-0000-4000-8000-000000000060', 'Solapur', 'Maharashtra', FALSE, NULL, FALSE, 69),

    -- Gujarat
    ('c0000000-0000-4000-8000-000000000061', 'Ahmedabad', 'Gujarat', FALSE, 'amdavad', FALSE, 70),
    ('c0000000-0000-4000-8000-000000000062', 'Surat', 'Gujarat', FALSE, NULL, FALSE, 71),
    ('c0000000-0000-4000-8000-000000000063', 'Vadodara', 'Gujarat', FALSE, 'baroda', FALSE, 72),
    ('c0000000-0000-4000-8000-000000000064', 'Rajkot', 'Gujarat', FALSE, NULL, FALSE, 73),
    ('c0000000-0000-4000-8000-000000000065', 'Gandhinagar', 'Gujarat', FALSE, NULL, FALSE, 74),

    -- North & NCR
    ('c0000000-0000-4000-8000-000000000066', 'Ghaziabad', 'Uttar Pradesh', FALSE, NULL, FALSE, 75),
    ('c0000000-0000-4000-8000-000000000067', 'Faridabad', 'Haryana', FALSE, NULL, FALSE, 76),
    ('c0000000-0000-4000-8000-000000000068', 'Chandigarh', 'Chandigarh', TRUE, 'mohali|panchkula', FALSE, 77),
    ('c0000000-0000-4000-8000-000000000069', 'Lucknow', 'Uttar Pradesh', FALSE, NULL, FALSE, 78),
    ('c0000000-0000-4000-8000-000000000070', 'Kanpur', 'Uttar Pradesh', FALSE, 'cawnpore', FALSE, 79),
    ('c0000000-0000-4000-8000-000000000071', 'Varanasi', 'Uttar Pradesh', FALSE, 'banaras|benares', FALSE, 80),
    ('c0000000-0000-4000-8000-000000000072', 'Prayagraj', 'Uttar Pradesh', FALSE, 'allahabad', FALSE, 81),
    ('c0000000-0000-4000-8000-000000000073', 'Agra', 'Uttar Pradesh', FALSE, NULL, FALSE, 82),
    ('c0000000-0000-4000-8000-000000000074', 'Meerut', 'Uttar Pradesh', FALSE, NULL, FALSE, 83),
    ('c0000000-0000-4000-8000-000000000075', 'Jaipur', 'Rajasthan', FALSE, 'pink city', FALSE, 84),
    ('c0000000-0000-4000-8000-000000000076', 'Udaipur', 'Rajasthan', FALSE, NULL, FALSE, 85),
    ('c0000000-0000-4000-8000-000000000077', 'Jodhpur', 'Rajasthan', FALSE, NULL, FALSE, 86),
    ('c0000000-0000-4000-8000-000000000078', 'Kota', 'Rajasthan', FALSE, NULL, FALSE, 87),
    ('c0000000-0000-4000-8000-000000000079', 'Ajmer', 'Rajasthan', FALSE, NULL, FALSE, 88),
    ('c0000000-0000-4000-8000-000000000080', 'Indore', 'Madhya Pradesh', FALSE, NULL, FALSE, 89),
    ('c0000000-0000-4000-8000-000000000081', 'Bhopal', 'Madhya Pradesh', FALSE, NULL, FALSE, 90),
    ('c0000000-0000-4000-8000-000000000082', 'Jabalpur', 'Madhya Pradesh', FALSE, NULL, FALSE, 91),
    ('c0000000-0000-4000-8000-000000000083', 'Gwalior', 'Madhya Pradesh', FALSE, NULL, FALSE, 92),
    ('c0000000-0000-4000-8000-000000000084', 'Amritsar', 'Punjab', FALSE, NULL, FALSE, 93),
    ('c0000000-0000-4000-8000-000000000085', 'Ludhiana', 'Punjab', FALSE, NULL, FALSE, 94),
    ('c0000000-0000-4000-8000-000000000086', 'Jalandhar', 'Punjab', FALSE, NULL, FALSE, 95),
    ('c0000000-0000-4000-8000-000000000087', 'Mohali', 'Punjab', FALSE, 'sahibzada ajit singh nagar', FALSE, 96),
    ('c0000000-0000-4000-8000-000000000088', 'Dehradun', 'Uttarakhand', FALSE, NULL, FALSE, 97),
    ('c0000000-0000-4000-8000-000000000089', 'Haridwar', 'Uttarakhand', FALSE, NULL, FALSE, 98),
    ('c0000000-0000-4000-8000-000000000090', 'Shimla', 'Himachal Pradesh', FALSE, NULL, FALSE, 99),
    ('c0000000-0000-4000-8000-000000000091', 'Jammu', 'Jammu and Kashmir', TRUE, NULL, FALSE, 100),
    ('c0000000-0000-4000-8000-000000000092', 'Srinagar', 'Jammu and Kashmir', TRUE, NULL, FALSE, 101),
    ('c0000000-0000-4000-8000-000000000093', 'Leh', 'Ladakh', TRUE, NULL, FALSE, 102),

    -- East, Central & North-East
    ('c0000000-0000-4000-8000-000000000094', 'Kolkata', 'West Bengal', FALSE, 'calcutta', FALSE, 103),
    ('c0000000-0000-4000-8000-000000000095', 'Howrah', 'West Bengal', FALSE, NULL, FALSE, 104),
    ('c0000000-0000-4000-8000-000000000096', 'Siliguri', 'West Bengal', FALSE, NULL, FALSE, 105),
    ('c0000000-0000-4000-8000-000000000097', 'Durgapur', 'West Bengal', FALSE, NULL, FALSE, 106),
    ('c0000000-0000-4000-8000-000000000098', 'Bhubaneswar', 'Odisha', FALSE, NULL, FALSE, 107),
    ('c0000000-0000-4000-8000-000000000099', 'Cuttack', 'Odisha', FALSE, NULL, FALSE, 108),
    ('c0000000-0000-4000-8000-000000000100', 'Patna', 'Bihar', FALSE, NULL, FALSE, 109),
    ('c0000000-0000-4000-8000-000000000101', 'Gaya', 'Bihar', FALSE, NULL, FALSE, 110),
    ('c0000000-0000-4000-8000-000000000102', 'Ranchi', 'Jharkhand', FALSE, NULL, FALSE, 111),
    ('c0000000-0000-4000-8000-000000000103', 'Jamshedpur', 'Jharkhand', FALSE, 'tatanagar', FALSE, 112),
    ('c0000000-0000-4000-8000-000000000104', 'Raipur', 'Chhattisgarh', FALSE, NULL, FALSE, 113),
    ('c0000000-0000-4000-8000-000000000105', 'Guwahati', 'Assam', FALSE, 'gauhati', FALSE, 114),
    ('c0000000-0000-4000-8000-000000000106', 'Shillong', 'Meghalaya', FALSE, NULL, FALSE, 115),
    ('c0000000-0000-4000-8000-000000000107', 'Imphal', 'Manipur', FALSE, NULL, FALSE, 116),
    ('c0000000-0000-4000-8000-000000000108', 'Agartala', 'Tripura', FALSE, NULL, FALSE, 117),
    ('c0000000-0000-4000-8000-000000000109', 'Aizawl', 'Mizoram', FALSE, NULL, FALSE, 118),
    ('c0000000-0000-4000-8000-000000000110', 'Kohima', 'Nagaland', FALSE, NULL, FALSE, 119),
    ('c0000000-0000-4000-8000-000000000111', 'Itanagar', 'Arunachal Pradesh', FALSE, NULL, FALSE, 120),
    ('c0000000-0000-4000-8000-000000000112', 'Gangtok', 'Sikkim', FALSE, NULL, FALSE, 121),
    ('c0000000-0000-4000-8000-000000000113', 'Panaji', 'Goa', FALSE, 'panjim|goa', FALSE, 122),
    ('c0000000-0000-4000-8000-000000000114', 'Puducherry', 'Puducherry', TRUE, 'pondicherry', FALSE, 123),
    ('c0000000-0000-4000-8000-000000000115', 'Port Blair', 'Andaman and Nicobar Islands', TRUE, 'sri vijaya puram', FALSE, 124),
    ('c0000000-0000-4000-8000-000000000116', 'Daman', 'Dadra and Nagar Haveli and Daman and Diu', TRUE, NULL, FALSE, 125),
    ('c0000000-0000-4000-8000-000000000117', 'Silvassa', 'Dadra and Nagar Haveli and Daman and Diu', TRUE, NULL, FALSE, 126),
    ('c0000000-0000-4000-8000-000000000118', 'Kavaratti', 'Lakshadweep', TRUE, NULL, FALSE, 127)
ON CONFLICT DO NOTHING;
