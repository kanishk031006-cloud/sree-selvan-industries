-- V3: Materials, BOM, Inventory & Stock Transaction Ledger

CREATE TABLE material_categories (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code           VARCHAR(50) NOT NULL UNIQUE,
    name           VARCHAR(120) NOT NULL,
    description    TEXT,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE materials (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id        UUID NOT NULL REFERENCES material_categories(id),
    material_code      VARCHAR(60) NOT NULL UNIQUE,
    name               VARCHAR(180) NOT NULL,
    specification      VARCHAR(255),
    grade              VARCHAR(80),
    thickness_mm       NUMERIC(8, 3),
    unit_of_measure    VARCHAR(30) NOT NULL CHECK (unit_of_measure IN ('KG', 'PIECE', 'METRE', 'SQFT', 'LITRE', 'BOX')),
    weight_per_unit_kg NUMERIC(12, 4),
    minimum_stock      NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (minimum_stock >= 0),
    reorder_quantity   NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (reorder_quantity >= 0),
    last_purchase_rate NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (last_purchase_rate >= 0),
    is_sample_data     BOOLEAN NOT NULL DEFAULT FALSE,
    is_active          BOOLEAN NOT NULL DEFAULT TRUE,
    deleted_at         TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE material_rates (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    material_id    UUID NOT NULL REFERENCES materials(id) ON DELETE CASCADE,
    rate_unit      VARCHAR(30) NOT NULL CHECK (rate_unit IN ('PER_KG', 'PER_PIECE', 'PER_METRE', 'PER_SQFT', 'PER_LITRE')),
    rate_amount    NUMERIC(14, 2) NOT NULL CHECK (rate_amount >= 0),
    effective_from TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    effective_to   TIMESTAMPTZ,
    is_current     BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by     UUID REFERENCES users(id) ON DELETE SET NULL,
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE material_bom (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    template_id        UUID NOT NULL REFERENCES fabrication_templates(id) ON DELETE CASCADE,
    material_id        UUID NOT NULL REFERENCES materials(id),
    quantity_per_unit  NUMERIC(12, 4) NOT NULL CHECK (quantity_per_unit > 0),
    scaling_basis      VARCHAR(30) NOT NULL DEFAULT 'FIXED' CHECK (scaling_basis IN ('FIXED', 'PER_SQFT', 'PER_FOOT_PERIMETER', 'PER_UNIT')),
    wastage_percent    NUMERIC(5, 2) NOT NULL DEFAULT 0.00 CHECK (wastage_percent >= 0),
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE inventory (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    material_id     UUID NOT NULL UNIQUE REFERENCES materials(id) ON DELETE CASCADE,
    available_stock NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (available_stock >= 0),
    reserved_stock  NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (reserved_stock >= 0),
    consumed_stock  NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (consumed_stock >= 0),
    warehouse_loc   VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0,
    last_audited_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE stock_transactions (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    material_id           UUID NOT NULL REFERENCES materials(id),
    transaction_type      VARCHAR(30) NOT NULL CHECK (transaction_type IN ('RECEIPT', 'RESERVE', 'RELEASE', 'CONSUME', 'ADJUSTMENT_IN', 'ADJUSTMENT_OUT')),
    quantity              NUMERIC(12, 4) NOT NULL CHECK (quantity > 0),
    unit_cost             NUMERIC(14, 2),
    available_after       NUMERIC(12, 4) NOT NULL CHECK (available_after >= 0),
    reserved_after        NUMERIC(12, 4) NOT NULL CHECK (reserved_after >= 0),
    consumed_after        NUMERIC(12, 4) NOT NULL CHECK (consumed_after >= 0),
    reference_type        VARCHAR(50) NOT NULL,
    reference_id          UUID,
    remarks               TEXT,
    created_by            UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_materials_category ON materials (category_id, is_active);
CREATE INDEX idx_material_rates_current ON material_rates (material_id, is_current);
CREATE INDEX idx_material_bom_template ON material_bom (template_id);
CREATE INDEX idx_stock_transactions_material_date ON stock_transactions (material_id, created_at DESC);
CREATE INDEX idx_stock_transactions_ref ON stock_transactions (reference_type, reference_id);
