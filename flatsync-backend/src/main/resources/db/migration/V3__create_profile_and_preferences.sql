-- =============================================================================
-- FlatSync User Profile, Purposes & Preferences Schema (PostgreSQL)
-- Version: V3
-- Note: full_name and email remain strictly in `users` (no duplication).
-- All timestamps stored in UTC (TIMESTAMPTZ). Primary keys use UUID.
-- =============================================================================

-- TABLE 1: user_profiles (1:1 with users)
CREATE TABLE user_profiles (
    id                      UUID PRIMARY KEY,
    user_id                 UUID         NOT NULL,
    profile_image_key       VARCHAR(255),
    mobile_number           VARCHAR(20),
    date_of_birth           DATE,
    gender                  VARCHAR(30),
    occupation              VARCHAR(40),
    current_city            VARCHAR(100),
    bio                     VARCHAR(300),
    onboarding_completed    BOOLEAN      NOT NULL DEFAULT FALSE,
    onboarding_step         VARCHAR(40)  NOT NULL DEFAULT 'PERSONAL_INFO',
    onboarding_completed_at TIMESTAMPTZ,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_user_profiles_user_id UNIQUE (user_id),
    CONSTRAINT fk_user_profiles_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_user_profiles_gender CHECK (
        gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER', 'PREFER_NOT_TO_SAY')
    ),
    CONSTRAINT chk_user_profiles_occupation CHECK (
        occupation IS NULL OR occupation IN (
            'STUDENT', 'WORKING_PROFESSIONAL', 'FREELANCER', 'BUSINESS_OWNER', 'OTHER'
        )
    ),
    CONSTRAINT chk_user_profiles_onboarding_step CHECK (
        onboarding_step IN (
            'PERSONAL_INFO', 'PURPOSE_SELECTION', 'LIFESTYLE_PREFERENCES',
            'LOCATION_BUDGET', 'COMPLETED'
        )
    )
);

CREATE INDEX idx_user_profiles_onboarding_completed ON user_profiles (onboarding_completed);
CREATE INDEX idx_user_profiles_current_city ON user_profiles (current_city);

-- TABLE 2: user_purposes (many-to-one with users, composite PK)
CREATE TABLE user_purposes (
    user_id     UUID        NOT NULL,
    purpose     VARCHAR(30) NOT NULL,

    CONSTRAINT pk_user_purposes PRIMARY KEY (user_id, purpose),
    CONSTRAINT fk_user_purposes_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_user_purposes_value CHECK (
        purpose IN ('FIND_FLAT', 'FIND_FLATMATE', 'LIST_FLAT', 'MANAGE_FLAT')
    )
);

-- TABLE 3: lifestyle_preferences (1:1 with users, all fields optional)
CREATE TABLE lifestyle_preferences (
    id                  UUID PRIMARY KEY,
    user_id             UUID         NOT NULL,
    food_preference     VARCHAR(30),
    smoking             VARCHAR(30),
    drinking            VARCHAR(30),
    sleep_schedule      VARCHAR(30),
    cleanliness         VARCHAR(30),
    pet_preference      VARCHAR(30),
    guest_frequency     VARCHAR(30),
    working_mode        VARCHAR(30),
    personality         VARCHAR(30),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_lifestyle_preferences_user_id UNIQUE (user_id),
    CONSTRAINT fk_lifestyle_preferences_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_lifestyle_food CHECK (
        food_preference IS NULL OR food_preference IN (
            'VEGETARIAN', 'NON_VEGETARIAN', 'VEGAN', 'EGGETARIAN', 'OTHER'
        )
    ),
    CONSTRAINT chk_lifestyle_smoking CHECK (
        smoking IS NULL OR smoking IN ('YES', 'NO', 'OCCASIONALLY')
    ),
    CONSTRAINT chk_lifestyle_drinking CHECK (
        drinking IS NULL OR drinking IN ('YES', 'NO', 'OCCASIONALLY')
    ),
    CONSTRAINT chk_lifestyle_sleep CHECK (
        sleep_schedule IS NULL OR sleep_schedule IN ('EARLY_BIRD', 'NIGHT_OWL', 'FLEXIBLE')
    ),
    CONSTRAINT chk_lifestyle_cleanliness CHECK (
        cleanliness IS NULL OR cleanliness IN ('RELAXED', 'MODERATE', 'VERY_CLEAN')
    ),
    CONSTRAINT chk_lifestyle_pets CHECK (
        pet_preference IS NULL OR pet_preference IN ('PET_FRIENDLY', 'NOT_COMFORTABLE', 'FLEXIBLE')
    ),
    CONSTRAINT chk_lifestyle_guests CHECK (
        guest_frequency IS NULL OR guest_frequency IN ('RARELY', 'OCCASIONALLY', 'FREQUENTLY')
    ),
    CONSTRAINT chk_lifestyle_working_mode CHECK (
        working_mode IS NULL OR working_mode IN ('OFFICE', 'REMOTE', 'HYBRID', 'OTHER')
    ),
    CONSTRAINT chk_lifestyle_personality CHECK (
        personality IS NULL OR personality IN ('INTROVERT', 'EXTROVERT', 'AMBIVERT')
    )
);

-- TABLE 4: discovery_preferences (1:1 with users, NUMERIC for budgets)
CREATE TABLE discovery_preferences (
    id                          UUID PRIMARY KEY,
    user_id                     UUID           NOT NULL,
    preferred_city              VARCHAR(100),
    minimum_budget              NUMERIC(12, 2),
    maximum_budget              NUMERIC(12, 2),
    move_in_date                DATE,
    flexible_move_in            BOOLEAN        NOT NULL DEFAULT FALSE,
    room_sharing_preference     VARCHAR(30),
    furnishing_preference       VARCHAR(30),
    created_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_discovery_preferences_user_id UNIQUE (user_id),
    CONSTRAINT fk_discovery_preferences_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_discovery_min_budget CHECK (
        minimum_budget IS NULL OR minimum_budget >= 0
    ),
    CONSTRAINT chk_discovery_max_budget CHECK (
        maximum_budget IS NULL OR maximum_budget >= 0
    ),
    CONSTRAINT chk_discovery_budget_range CHECK (
        minimum_budget IS NULL OR maximum_budget IS NULL OR minimum_budget <= maximum_budget
    ),
    CONSTRAINT chk_discovery_room_sharing CHECK (
        room_sharing_preference IS NULL OR room_sharing_preference IN (
            'PRIVATE_ROOM', 'DOUBLE_SHARING', 'TRIPLE_SHARING', 'FLEXIBLE'
        )
    ),
    CONSTRAINT chk_discovery_furnishing CHECK (
        furnishing_preference IS NULL OR furnishing_preference IN (
            'FULLY_FURNISHED', 'SEMI_FURNISHED', 'UNFURNISHED', 'FLEXIBLE'
        )
    )
);

CREATE INDEX idx_discovery_preferences_city ON discovery_preferences (preferred_city);

-- TABLE 5: preferred_localities (1:N with discovery_preferences)
CREATE TABLE preferred_localities (
    id                          UUID PRIMARY KEY,
    discovery_preference_id     UUID         NOT NULL,
    locality_name               VARCHAR(100) NOT NULL,

    CONSTRAINT fk_preferred_localities_discovery FOREIGN KEY (discovery_preference_id)
        REFERENCES discovery_preferences (id) ON DELETE CASCADE,
    CONSTRAINT uq_preferred_localities_pair UNIQUE (discovery_preference_id, locality_name)
);
