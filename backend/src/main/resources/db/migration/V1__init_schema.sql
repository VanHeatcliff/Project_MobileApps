-- =====================================================================
--  Rindawn - Skema awal database (PostgreSQL 14+)
--  Dijalankan otomatis oleh Flyway saat backend start.
--  JANGAN mengubah file ini setelah dijalankan; buat V2__xxx.sql baru.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. USERS & AUTH
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name      VARCHAR(120) NOT NULL,
    email          VARCHAR(254) NOT NULL,
    password_hash  VARCHAR(100),                 -- NULL bila akun hanya via Google
    google_sub     VARCHAR(64) UNIQUE,           -- "sub" dari Google ID token
    avatar_url     TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_users_email ON users (email);   -- email selalu disimpan lowercase

CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  CHAR(64) NOT NULL UNIQUE,         -- SHA-256 dari refresh token (token asli tidak disimpan)
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_tokens_user ON refresh_tokens (user_id);

-- ---------------------------------------------------------------------
-- 2. GARDEN PROFILE (GardenPreferencesScreen) & KUOTA AI
-- ---------------------------------------------------------------------
CREATE TABLE garden_profiles (
    user_id           UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    location          VARCHAR(10)  CHECK (location IN ('indoor', 'outdoor')),
    size              VARCHAR(10)  CHECK (size IN ('small', 'medium', 'large', 'custom')),
    custom_size_text  VARCHAR(60),
    sunlight          VARCHAR(16)  CHECK (sunlight IN ('full_sun', 'partial_shade', 'full_shade')),
    atmosphere        VARCHAR(16)  CHECK (atmosphere IN ('tropical', 'minimalist', 'elegant', 'natural')),
    maintenance       VARCHAR(10)  CHECK (maintenance IN ('low', 'medium', 'high')),
    city              VARCHAR(100),
    latitude          DOUBLE PRECISION,
    longitude         DOUBLE PRECISION,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE ai_quotas (
    user_id       UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    quota_total   INT  NOT NULL CHECK (quota_total >= 0),
    quota_used    INT  NOT NULL DEFAULT 0 CHECK (quota_used >= 0),
    period_start  DATE NOT NULL                    -- tanggal (zona APP_TIMEZONE) kuota terakhir di-reset
);

-- ---------------------------------------------------------------------
-- 3. MASTER DATA DARI DATASET
--    plants            <- datasets/plants/plants.csv
--    nurseries         <- datasets/nurseries/nurseries.csv
--    nursery_inventory <- datasets/nurseries/nursery_inventory.csv
--    contractors       <- datasets/contractors/contractors.csv
-- ---------------------------------------------------------------------
CREATE TABLE plants (
    id                VARCHAR(64) PRIMARY KEY,      -- slug, mis. 'monstera_deliciosa'
    name              VARCHAR(120) NOT NULL,
    local_name        VARCHAR(120),
    scientific_name   VARCHAR(160),
    category          VARCHAR(16) NOT NULL CHECK (category IN ('trees', 'shrubs', 'groundcover')),
    description       TEXT,
    light_levels      TEXT[] NOT NULL DEFAULT '{}', -- subset {full_sun, partial_shade, full_shade}
    water_need        VARCHAR(10) NOT NULL CHECK (water_need IN ('low', 'moderate', 'high')),
    maintenance       VARCHAR(10) NOT NULL CHECK (maintenance IN ('low', 'medium', 'high')),
    placement         VARCHAR(10) NOT NULL CHECK (placement IN ('indoor', 'outdoor', 'both')),
    styles            TEXT[] NOT NULL DEFAULT '{}', -- {tropical, minimalist, japanese, cottage, modern, elegant, natural}
    traits            TEXT[] NOT NULL DEFAULT '{}', -- {flowering, fragrant, air_purifying, ...}
    suitable_sizes    TEXT[] NOT NULL DEFAULT '{small,medium,large}',
    mature_height_cm  INT,
    pet_safe          BOOLEAN,
    price_min_idr     INT,
    price_max_idr     INT,
    light_label       VARCHAR(40),                  -- teks pill UI, mis. 'Part Shade'
    water_label       VARCHAR(40),                  -- mis. 'Moderate'
    care_label        VARCHAR(40),                  -- mis. 'Easy'
    image_url         TEXT,                         -- URL penuh ATAU nama file di datasets/plants/images/
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_plants_category ON plants (category);
CREATE INDEX ix_plants_styles   ON plants USING GIN (styles);
CREATE INDEX ix_plants_traits   ON plants USING GIN (traits);

CREATE TABLE nurseries (
    id              VARCHAR(64) PRIMARY KEY,
    name            VARCHAR(160) NOT NULL,
    description     TEXT,
    city            VARCHAR(100) NOT NULL,
    province        VARCHAR(100),
    address         TEXT,
    latitude        DOUBLE PRECISION,
    longitude       DOUBLE PRECISION,
    phone           VARCHAR(30),
    whatsapp        VARCHAR(30),                   -- format internasional tanpa '+', mis. 6281234567890
    email           VARCHAR(254),
    instagram       VARCHAR(60),
    website         TEXT,
    specialties     TEXT[] NOT NULL DEFAULT '{}',
    styles          TEXT[] NOT NULL DEFAULT '{}',
    species_count   INT,
    rating          NUMERIC(2, 1) CHECK (rating BETWEEN 0 AND 5),
    review_count    INT NOT NULL DEFAULT 0,
    opening_hours   VARCHAR(120),
    image_url       TEXT,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_nurseries_city ON nurseries (lower(city));

CREATE TABLE nursery_inventory (
    nursery_id    VARCHAR(64) NOT NULL REFERENCES nurseries (id) ON DELETE CASCADE,
    plant_id      VARCHAR(64) NOT NULL REFERENCES plants (id) ON DELETE CASCADE,
    price_idr     INT,
    stock_status  VARCHAR(12) NOT NULL DEFAULT 'in_stock'
                  CHECK (stock_status IN ('in_stock', 'low_stock', 'preorder', 'out_of_stock')),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (nursery_id, plant_id)
);
CREATE INDEX ix_inventory_plant ON nursery_inventory (plant_id);

CREATE TABLE contractors (
    id                VARCHAR(64) PRIMARY KEY,
    name              VARCHAR(160) NOT NULL,
    description       TEXT,
    city              VARCHAR(100) NOT NULL,
    province          VARCHAR(100),
    address           TEXT,
    latitude          DOUBLE PRECISION,
    longitude         DOUBLE PRECISION,
    phone             VARCHAR(30),
    whatsapp          VARCHAR(30),
    email             VARCHAR(254),
    instagram         VARCHAR(60),
    website           TEXT,
    services          TEXT[] NOT NULL DEFAULT '{}', -- {design, installation, maintenance, hardscape, irrigation, vertical_garden, ...}
    styles            TEXT[] NOT NULL DEFAULT '{}',
    min_budget_idr    BIGINT,
    max_budget_idr    BIGINT,
    years_experience  INT,
    project_count     INT,
    rating            NUMERIC(2, 1) CHECK (rating BETWEEN 0 AND 5),
    review_count      INT NOT NULL DEFAULT 0,
    image_url         TEXT,
    portfolio_urls    TEXT[] NOT NULL DEFAULT '{}',
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_contractors_city ON contractors (lower(city));

-- ---------------------------------------------------------------------
-- 4. HASIL DESAIN TAMAN (HomeScreen -> GardenResultsScreen)
-- ---------------------------------------------------------------------
CREATE TABLE garden_designs (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    description       TEXT NOT NULL,
    mood              VARCHAR(16),
    key_points        JSONB,                       -- hasil ekstraksi model NLP (TFLite) di Android
    profile_snapshot  JSONB,                       -- salinan garden profile saat generate
    title             VARCHAR(160) NOT NULL,
    subtitle          TEXT NOT NULL,
    style_tag         VARCHAR(40),
    light_tag         VARCHAR(40),
    maintenance_tag   VARCHAR(40),
    hero_image_url    TEXT,                         -- hasil Gemini, disimpan di storage/generated/
    image_prompt      TEXT,
    image_status      VARCHAR(12) NOT NULL DEFAULT 'pending'
                      CHECK (image_status IN ('pending', 'generated', 'skipped', 'failed')),
    source_photo_url  TEXT,                         -- foto taman yang diupload user (opsional)
    is_saved          BOOLEAN NOT NULL DEFAULT FALSE,
    saved_at          TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_designs_user_created ON garden_designs (user_id, created_at DESC);

CREATE TABLE garden_design_plants (
    design_id      UUID NOT NULL REFERENCES garden_designs (id) ON DELETE CASCADE,
    plant_id       VARCHAR(64) NOT NULL REFERENCES plants (id),
    position       SMALLINT NOT NULL,
    match_percent  SMALLINT NOT NULL,
    PRIMARY KEY (design_id, plant_id)
);

-- Tanaman yang ditandai '+' di PlantRecommendationsScreen
CREATE TABLE user_selected_plants (
    user_id   UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    plant_id  VARCHAR(64) NOT NULL REFERENCES plants (id) ON DELETE CASCADE,
    added_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, plant_id)
);

-- ---------------------------------------------------------------------
-- 5. LEAD KE PARTNER (tombol Contact di PartnerRecommendationsScreen)
-- ---------------------------------------------------------------------
CREATE TABLE partner_leads (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    partner_type  VARCHAR(12) NOT NULL CHECK (partner_type IN ('contractor', 'nursery')),
    partner_id    VARCHAR(64) NOT NULL,
    design_id     UUID REFERENCES garden_designs (id) ON DELETE SET NULL,
    message       TEXT,
    channel       VARCHAR(16) NOT NULL DEFAULT 'whatsapp',
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_leads_partner ON partner_leads (partner_type, partner_id);
