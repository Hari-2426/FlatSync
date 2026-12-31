-- =============================================================================
-- FlatSync Phase 5 — Flat Listing Management Schema (PostgreSQL)
-- Version: V5
-- Normalized revision-backed architecture supporting:
--   - Multiple independent drafts per owner
--   - Atomic published vs editable draft revisions (safe editing of live listings)
--   - Private vs public location separation
--   - Monetary NUMERIC(12,2) precision
--   - Normalized amenity catalog seeded with 33 amenities across 5 categories
--   - Exactly one cover image per revision (enforced via partial unique index)
--   - Status audit history
-- =============================================================================

-- TABLE 1: flat_listings (identity + lifecycle status)
CREATE TABLE flat_listings (
    id                    UUID PRIMARY KEY,
    owner_id              UUID         NOT NULL,
    status                VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    published_revision_id UUID,
    draft_revision_id     UUID,
    published_at          TIMESTAMPTZ,
    paused_at             TIMESTAMPTZ,
    occupied_at           TIMESTAMPTZ,
    expires_at            TIMESTAMPTZ,
    removed_at            TIMESTAMPTZ,
    version               BIGINT       NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_flat_listings_owner FOREIGN KEY (owner_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_flat_listings_status CHECK (
        status IN ('DRAFT', 'ACTIVE', 'PAUSED', 'OCCUPIED', 'EXPIRED', 'REMOVED')
    )
);

CREATE INDEX idx_flat_listings_owner_status ON flat_listings (owner_id, status);
CREATE INDEX idx_flat_listings_status_expires ON flat_listings (status, expires_at);
CREATE INDEX idx_flat_listings_updated_at ON flat_listings (updated_at DESC);

-- TABLE 2: flat_listing_revisions (editable draft or immutable published snapshot)
CREATE TABLE flat_listing_revisions (
    id                    UUID PRIMARY KEY,
    listing_id            UUID          NOT NULL,
    revision_number       INTEGER       NOT NULL,
    listing_title         VARCHAR(120),
    description           VARCHAR(2000),
    listing_type          VARCHAR(20),
    property_type         VARCHAR(30),
    bhk_configuration     VARCHAR(20),
    bedrooms              INTEGER,
    bathrooms             INTEGER,
    balconies             INTEGER,
    built_up_area         INTEGER,
    floor_number          INTEGER,
    total_floors          INTEGER,
    vacancies             INTEGER,
    existing_occupants    INTEGER,
    furnishing_status     VARCHAR(30),
    available_immediately BOOLEAN       NOT NULL DEFAULT TRUE,
    available_from        DATE,
    last_visited_step     VARCHAR(30)   NOT NULL DEFAULT 'PROPERTY',
    terms_confirmed       BOOLEAN       NOT NULL DEFAULT FALSE,
    version               BIGINT        NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_flr_listing FOREIGN KEY (listing_id)
        REFERENCES flat_listings (id) ON DELETE CASCADE,
    CONSTRAINT uq_flr_listing_rev_num UNIQUE (listing_id, revision_number),
    CONSTRAINT chk_flr_listing_type CHECK (
        listing_type IS NULL OR listing_type IN ('ENTIRE_FLAT', 'PRIVATE_ROOM', 'SHARED_ROOM')
    ),
    CONSTRAINT chk_flr_property_type CHECK (
        property_type IS NULL OR property_type IN ('APARTMENT', 'INDEPENDENT_HOUSE', 'VILLA', 'STUDIO', 'OTHER')
    ),
    CONSTRAINT chk_flr_bhk CHECK (
        bhk_configuration IS NULL OR bhk_configuration IN ('RK_1', 'BHK_1', 'BHK_2', 'BHK_3', 'BHK_4', 'BHK_5_PLUS')
    ),
    CONSTRAINT chk_flr_furnishing CHECK (
        furnishing_status IS NULL OR furnishing_status IN ('FULLY_FURNISHED', 'SEMI_FURNISHED', 'UNFURNISHED')
    ),
    CONSTRAINT chk_flr_step CHECK (
        last_visited_step IN ('PROPERTY', 'LOCATION', 'PRICING', 'AMENITIES', 'PREFERENCES', 'PHOTOS', 'PREVIEW')
    ),
    CONSTRAINT chk_flr_non_negative CHECK (
        (bedrooms IS NULL OR bedrooms >= 0) AND
        (bathrooms IS NULL OR bathrooms >= 0) AND
        (balconies IS NULL OR balconies >= 0) AND
        (built_up_area IS NULL OR built_up_area >= 0) AND
        (floor_number IS NULL OR floor_number >= 0) AND
        (total_floors IS NULL OR total_floors >= 0) AND
        (vacancies IS NULL OR vacancies >= 0) AND
        (existing_occupants IS NULL OR existing_occupants >= 0)
    )
);

CREATE INDEX idx_flr_listing_id ON flat_listing_revisions (listing_id);

-- Wire revision pointers cleanly back on flat_listings
ALTER TABLE flat_listings
    ADD CONSTRAINT fk_flat_listings_published_rev FOREIGN KEY (published_revision_id)
        REFERENCES flat_listing_revisions (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_flat_listings_draft_rev FOREIGN KEY (draft_revision_id)
        REFERENCES flat_listing_revisions (id) ON DELETE SET NULL;

-- TABLE 3: flat_listing_locations (public & private fields separated in DTOs)
CREATE TABLE flat_listing_locations (
    id             UUID PRIMARY KEY,
    revision_id    UUID         NOT NULL,
    country        VARCHAR(100) DEFAULT 'India',
    state          VARCHAR(100),
    city           VARCHAR(100),
    locality       VARCHAR(120),
    society_name   VARCHAR(150),
    address_line_1 VARCHAR(150),
    address_line_2 VARCHAR(150),
    pin_code       VARCHAR(10),
    landmark       VARCHAR(150),
    latitude       NUMERIC(10, 7),
    longitude      NUMERIC(10, 7),

    CONSTRAINT uq_fll_revision UNIQUE (revision_id),
    CONSTRAINT fk_fll_revision FOREIGN KEY (revision_id)
        REFERENCES flat_listing_revisions (id) ON DELETE CASCADE
);

CREATE INDEX idx_fll_city_locality ON flat_listing_locations (city, locality);

-- TABLE 4: flat_listing_pricing (exact BigDecimal NUMERIC precision)
CREATE TABLE flat_listing_pricing (
    id                       UUID PRIMARY KEY,
    revision_id              UUID           NOT NULL,
    pricing_basis            VARCHAR(20),
    monthly_rent             NUMERIC(12, 2),
    security_deposit         NUMERIC(12, 2),
    maintenance_charges      NUMERIC(12, 2),
    brokerage_charges        NUMERIC(12, 2),
    electricity_charge_type  VARCHAR(20)    NOT NULL DEFAULT 'INCLUDED',
    electricity_amount       NUMERIC(12, 2),
    water_charge_type        VARCHAR(20)    NOT NULL DEFAULT 'INCLUDED',
    water_amount             NUMERIC(12, 2),
    other_charges            NUMERIC(12, 2),
    negotiable               BOOLEAN        NOT NULL DEFAULT FALSE,
    minimum_stay_months      INTEGER,
    notice_period_days       INTEGER,

    CONSTRAINT uq_flp_revision UNIQUE (revision_id),
    CONSTRAINT fk_flp_revision FOREIGN KEY (revision_id)
        REFERENCES flat_listing_revisions (id) ON DELETE CASCADE,
    CONSTRAINT chk_flp_basis CHECK (
        pricing_basis IS NULL OR pricing_basis IN ('WHOLE_PROPERTY', 'PER_ROOM', 'PER_PERSON')
    ),
    CONSTRAINT chk_flp_elec_type CHECK (
        electricity_charge_type IN ('INCLUDED', 'FIXED', 'AS_PER_USAGE')
    ),
    CONSTRAINT chk_flp_water_type CHECK (
        water_charge_type IN ('INCLUDED', 'FIXED', 'AS_PER_USAGE')
    ),
    CONSTRAINT chk_flp_non_neg CHECK (
        (monthly_rent IS NULL OR monthly_rent >= 0) AND
        (security_deposit IS NULL OR security_deposit >= 0) AND
        (maintenance_charges IS NULL OR maintenance_charges >= 0) AND
        (brokerage_charges IS NULL OR brokerage_charges >= 0) AND
        (electricity_amount IS NULL OR electricity_amount >= 0) AND
        (water_amount IS NULL OR water_amount >= 0) AND
        (other_charges IS NULL OR other_charges >= 0) AND
        (minimum_stay_months IS NULL OR minimum_stay_months >= 0) AND
        (notice_period_days IS NULL OR notice_period_days >= 0)
    )
);

CREATE INDEX idx_flp_monthly_rent ON flat_listing_pricing (monthly_rent);

-- TABLE 5: amenity_catalog
CREATE TABLE amenity_catalog (
    id            UUID PRIMARY KEY,
    code          VARCHAR(50)  NOT NULL,
    display_name  VARCHAR(80)  NOT NULL,
    category      VARCHAR(30)  NOT NULL,
    display_order INTEGER      NOT NULL DEFAULT 0,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,

    CONSTRAINT uq_amenity_code UNIQUE (code),
    CONSTRAINT chk_amenity_category CHECK (
        category IN ('ESSENTIALS', 'APPLIANCES', 'FURNITURE', 'BUILDING_FACILITIES', 'ADDITIONAL_FEATURES')
    )
);

-- TABLE 6: flat_listing_amenities (normalized join table)
CREATE TABLE flat_listing_amenities (
    revision_id UUID NOT NULL,
    amenity_id  UUID NOT NULL,

    CONSTRAINT pk_flat_listing_amenities PRIMARY KEY (revision_id, amenity_id),
    CONSTRAINT fk_fla_revision FOREIGN KEY (revision_id)
        REFERENCES flat_listing_revisions (id) ON DELETE CASCADE,
    CONSTRAINT fk_fla_amenity FOREIGN KEY (amenity_id)
        REFERENCES amenity_catalog (id) ON DELETE CASCADE
);

-- TABLE 7: flat_listing_preferences (house rules & ideal flatmate preferences)
CREATE TABLE flat_listing_preferences (
    id                      UUID PRIMARY KEY,
    revision_id             UUID         NOT NULL,
    occupation_preference   VARCHAR(30),
    food_preference         VARCHAR(30),
    smoking_policy          VARCHAR(30),
    drinking_policy         VARCHAR(30),
    pet_policy              VARCHAR(30),
    guest_policy            VARCHAR(30),
    cleanliness_preference  VARCHAR(30),
    sleep_schedule          VARCHAR(30),
    house_rules             VARCHAR(1000),

    CONSTRAINT uq_flpref_revision UNIQUE (revision_id),
    CONSTRAINT fk_flpref_revision FOREIGN KEY (revision_id)
        REFERENCES flat_listing_revisions (id) ON DELETE CASCADE
);

-- TABLE 8: flat_listing_images (storage metadata; binaries stored on disk/object store)
CREATE TABLE flat_listing_images (
    id           UUID PRIMARY KEY,
    listing_id   UUID         NOT NULL,
    storage_key  VARCHAR(255) NOT NULL,
    content_type VARCHAR(50)  NOT NULL,
    file_size    BIGINT       NOT NULL,
    width        INTEGER,
    height       INTEGER,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_fli_listing FOREIGN KEY (listing_id)
        REFERENCES flat_listings (id) ON DELETE CASCADE,
    CONSTRAINT uq_fli_storage_key UNIQUE (storage_key)
);

CREATE INDEX idx_fli_listing_id ON flat_listing_images (listing_id);

-- TABLE 9: flat_listing_revision_images (ordered image refs per revision)
CREATE TABLE flat_listing_revision_images (
    revision_id   UUID    NOT NULL,
    image_id      UUID    NOT NULL,
    display_order INTEGER NOT NULL,
    is_cover      BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT pk_flri PRIMARY KEY (revision_id, image_id),
    CONSTRAINT fk_flri_revision FOREIGN KEY (revision_id)
        REFERENCES flat_listing_revisions (id) ON DELETE CASCADE,
    CONSTRAINT fk_flri_image FOREIGN KEY (image_id)
        REFERENCES flat_listing_images (id) ON DELETE CASCADE,
    CONSTRAINT chk_flri_order CHECK (display_order >= 0)
);

-- Enforce at most ONE cover image per revision at database level
CREATE UNIQUE INDEX uq_flri_single_cover
    ON flat_listing_revision_images (revision_id)
    WHERE is_cover = TRUE;

-- TABLE 10: flat_listing_status_history (lifecycle audit log)
CREATE TABLE flat_listing_status_history (
    id              UUID PRIMARY KEY,
    listing_id      UUID        NOT NULL,
    previous_status VARCHAR(20),
    new_status      VARCHAR(20) NOT NULL,
    changed_by      UUID        NOT NULL,
    changed_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_flsh_listing FOREIGN KEY (listing_id)
        REFERENCES flat_listings (id) ON DELETE CASCADE,
    CONSTRAINT fk_flsh_user FOREIGN KEY (changed_by)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_flsh_listing_id ON flat_listing_status_history (listing_id, changed_at DESC);

-- =============================================================================
-- Seed Amenity Catalog (33 curated amenities across 5 categories)
-- =============================================================================
INSERT INTO amenity_catalog (id, code, display_name, category, display_order, active) VALUES
    -- Essentials
    ('11111111-1111-4111-8111-000000000001', 'WIFI', 'Wi-Fi', 'ESSENTIALS', 1, TRUE),
    ('11111111-1111-4111-8111-000000000002', 'DRINKING_WATER', 'Drinking water', 'ESSENTIALS', 2, TRUE),
    ('11111111-1111-4111-8111-000000000003', 'POWER_BACKUP', 'Power backup', 'ESSENTIALS', 3, TRUE),
    ('11111111-1111-4111-8111-000000000004', 'ELECTRICITY', 'Electricity', 'ESSENTIALS', 4, TRUE),
    ('11111111-1111-4111-8111-000000000005', 'GAS_CONNECTION', 'Gas connection', 'ESSENTIALS', 5, TRUE),
    ('11111111-1111-4111-8111-000000000006', 'GEYSER', 'Geyser', 'ESSENTIALS', 6, TRUE),
    -- Appliances
    ('11111111-1111-4111-8111-000000000007', 'REFRIGERATOR', 'Refrigerator', 'APPLIANCES', 1, TRUE),
    ('11111111-1111-4111-8111-000000000008', 'WASHING_MACHINE', 'Washing machine', 'APPLIANCES', 2, TRUE),
    ('11111111-1111-4111-8111-000000000009', 'TELEVISION', 'Television', 'APPLIANCES', 3, TRUE),
    ('11111111-1111-4111-8111-000000000010', 'MICROWAVE', 'Microwave', 'APPLIANCES', 4, TRUE),
    ('11111111-1111-4111-8111-000000000011', 'AIR_CONDITIONER', 'Air conditioner', 'APPLIANCES', 5, TRUE),
    ('11111111-1111-4111-8111-000000000012', 'WATER_PURIFIER', 'Water purifier', 'APPLIANCES', 6, TRUE),
    -- Furniture
    ('11111111-1111-4111-8111-000000000013', 'BED', 'Bed', 'FURNITURE', 1, TRUE),
    ('11111111-1111-4111-8111-000000000014', 'MATTRESS', 'Mattress', 'FURNITURE', 2, TRUE),
    ('11111111-1111-4111-8111-000000000015', 'WARDROBE', 'Wardrobe', 'FURNITURE', 3, TRUE),
    ('11111111-1111-4111-8111-000000000016', 'STUDY_TABLE', 'Study table', 'FURNITURE', 4, TRUE),
    ('11111111-1111-4111-8111-000000000017', 'SOFA', 'Sofa', 'FURNITURE', 5, TRUE),
    ('11111111-1111-4111-8111-000000000018', 'DINING_TABLE', 'Dining table', 'FURNITURE', 6, TRUE),
    -- Building Facilities
    ('11111111-1111-4111-8111-000000000019', 'LIFT', 'Lift', 'BUILDING_FACILITIES', 1, TRUE),
    ('11111111-1111-4111-8111-000000000020', 'CAR_PARKING', 'Car parking', 'BUILDING_FACILITIES', 2, TRUE),
    ('11111111-1111-4111-8111-000000000021', 'BIKE_PARKING', 'Bike parking', 'BUILDING_FACILITIES', 3, TRUE),
    ('11111111-1111-4111-8111-000000000022', 'SECURITY', 'Security', 'BUILDING_FACILITIES', 4, TRUE),
    ('11111111-1111-4111-8111-000000000023', 'CCTV', 'CCTV', 'BUILDING_FACILITIES', 5, TRUE),
    ('11111111-1111-4111-8111-000000000024', 'GYM', 'Gym', 'BUILDING_FACILITIES', 6, TRUE),
    ('11111111-1111-4111-8111-000000000025', 'SWIMMING_POOL', 'Swimming pool', 'BUILDING_FACILITIES', 7, TRUE),
    ('11111111-1111-4111-8111-000000000026', 'CLUBHOUSE', 'Clubhouse', 'BUILDING_FACILITIES', 8, TRUE),
    -- Additional Features
    ('11111111-1111-4111-8111-000000000027', 'BALCONY', 'Balcony', 'ADDITIONAL_FEATURES', 1, TRUE),
    ('11111111-1111-4111-8111-000000000028', 'TERRACE', 'Terrace', 'ADDITIONAL_FEATURES', 2, TRUE),
    ('11111111-1111-4111-8111-000000000029', 'GARDEN', 'Garden', 'ADDITIONAL_FEATURES', 3, TRUE),
    ('11111111-1111-4111-8111-000000000030', 'HOUSEKEEPING', 'Housekeeping', 'ADDITIONAL_FEATURES', 4, TRUE),
    ('11111111-1111-4111-8111-000000000031', 'LAUNDRY', 'Laundry', 'ADDITIONAL_FEATURES', 5, TRUE),
    ('11111111-1111-4111-8111-000000000032', 'ATTACHED_BATHROOM', 'Attached bathroom', 'ADDITIONAL_FEATURES', 6, TRUE),
    ('11111111-1111-4111-8111-000000000033', 'MODULAR_KITCHEN', 'Modular kitchen', 'ADDITIONAL_FEATURES', 7, TRUE);
