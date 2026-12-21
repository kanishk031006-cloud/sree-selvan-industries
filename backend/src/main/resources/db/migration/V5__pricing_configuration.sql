-- V5: Pricing Rules, Labour Rates, Finishing Rates, Transport Rates & Pricing Audit History

CREATE TABLE pricing_rules (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rule_code            VARCHAR(60) NOT NULL UNIQUE,
    rule_name            VARCHAR(150) NOT NULL,
    product_category_id  UUID REFERENCES product_categories(id) ON DELETE SET NULL,
    customer_id          UUID REFERENCES customers(id) ON DELETE SET NULL,
    pricing_method       VARCHAR(30) NOT NULL CHECK (pricing_method IN ('AREA_BASED', 'MATERIAL_BASED', 'CUSTOM_OVERRIDE')),
    area_rate_per_sqft   NUMERIC(14, 2) CHECK (area_rate_per_sqft >= 0),
    wastage_percent      NUMERIC(5, 2) NOT NULL DEFAULT 5.00 CHECK (wastage_percent >= 0),
    gst_rate_percent     NUMERIC(5, 2) NOT NULL DEFAULT 18.00 CHECK (gst_rate_percent >= 0),
    discount_cap_percent NUMERIC(5, 2) NOT NULL DEFAULT 10.00 CHECK (discount_cap_percent >= 0),
    effective_from       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    effective_to         TIMESTAMPTZ,
    is_active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_by           UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE labour_rates (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rate_code      VARCHAR(60) NOT NULL UNIQUE,
    operation_type VARCHAR(50) NOT NULL CHECK (operation_type IN ('FABRICATION', 'WELDING', 'CUTTING', 'INSTALLATION', 'FINISHING', 'OTHER')),
    description    VARCHAR(200) NOT NULL,
    rate_unit      VARCHAR(30) NOT NULL CHECK (rate_unit IN ('PER_KG', 'PER_SQFT', 'PER_HOUR', 'PER_UNIT', 'FLAT')),
    rate_amount    NUMERIC(14, 2) NOT NULL CHECK (rate_amount >= 0),
    effective_from TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    effective_to   TIMESTAMPTZ,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by     UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE finishing_rates (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rate_code      VARCHAR(60) NOT NULL UNIQUE,
    finish_type    VARCHAR(80) NOT NULL,
    description    VARCHAR(200),
    rate_unit      VARCHAR(30) NOT NULL CHECK (rate_unit IN ('PER_SQFT', 'PER_KG', 'PER_UNIT', 'FLAT')),
    rate_amount    NUMERIC(14, 2) NOT NULL CHECK (rate_amount >= 0),
    effective_from TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    effective_to   TIMESTAMPTZ,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by     UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE transport_rates (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rate_code           VARCHAR(60) NOT NULL UNIQUE,
    vehicle_type        VARCHAR(60) NOT NULL,
    min_weight_kg       NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    max_weight_kg       NUMERIC(12, 2) NOT NULL,
    rate_per_kg_per_km  NUMERIC(10, 4) NOT NULL CHECK (rate_per_kg_per_km >= 0),
    minimum_charge      NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (minimum_charge >= 0),
    loading_charge      NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (loading_charge >= 0),
    unloading_charge    NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (unloading_charge >= 0),
    trip_mode           VARCHAR(20) NOT NULL DEFAULT 'ONE_WAY' CHECK (trip_mode IN ('ONE_WAY', 'RETURN_TRIP')),
    return_multiplier   NUMERIC(4, 2) NOT NULL DEFAULT 1.00 CHECK (return_multiplier >= 1.00),
    effective_from      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    effective_to        TIMESTAMPTZ,
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by          UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE pricing_history (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rate_entity     VARCHAR(50) NOT NULL,
    rate_entity_id  UUID NOT NULL,
    previous_rate   JSONB,
    new_rate        JSONB NOT NULL,
    change_reason   TEXT,
    effective_date  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    changed_by      UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pricing_rules_lookup ON pricing_rules (product_category_id, customer_id, is_active);
CREATE INDEX idx_pricing_history_entity ON pricing_history (rate_entity, rate_entity_id, created_at DESC);
