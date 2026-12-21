-- V2: Product Catalog & Fabrication Templates

CREATE TABLE product_categories (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parent_id      UUID REFERENCES product_categories(id) ON DELETE SET NULL,
    name           VARCHAR(120) NOT NULL,
    slug           VARCHAR(120) NOT NULL UNIQUE,
    description    TEXT,
    image_url      TEXT,
    display_order  INTEGER NOT NULL DEFAULT 0,
    is_sample_data BOOLEAN NOT NULL DEFAULT FALSE,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE products (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id           UUID NOT NULL REFERENCES product_categories(id),
    sku                   VARCHAR(60) NOT NULL UNIQUE,
    name                  VARCHAR(180) NOT NULL,
    slug                  VARCHAR(180) NOT NULL UNIQUE,
    short_description     VARCHAR(400),
    description           TEXT,
    pricing_method        VARCHAR(30) NOT NULL CHECK (pricing_method IN ('AREA_BASED', 'MATERIAL_BASED', 'HYBRID')),
    is_customizable       BOOLEAN NOT NULL DEFAULT TRUE,
    default_width_ft      NUMERIC(10, 4),
    default_height_ft     NUMERIC(10, 4),
    estimated_weight_kg   NUMERIC(12, 4),
    hsn_sac_code          VARCHAR(20),
    gst_rate_percent      NUMERIC(5, 2) NOT NULL DEFAULT 18.00 CHECK (gst_rate_percent >= 0),
    is_featured           BOOLEAN NOT NULL DEFAULT FALSE,
    is_sample_data        BOOLEAN NOT NULL DEFAULT FALSE,
    is_active             BOOLEAN NOT NULL DEFAULT TRUE,
    deleted_at            TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE product_images (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id     UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    image_url      TEXT NOT NULL,
    storage_key    VARCHAR(255),
    alt_text       VARCHAR(255),
    is_primary     BOOLEAN NOT NULL DEFAULT FALSE,
    display_order  INTEGER NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE product_specifications (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id     UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    spec_key       VARCHAR(100) NOT NULL,
    spec_value     VARCHAR(255) NOT NULL,
    unit           VARCHAR(40),
    display_order  INTEGER NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE fabrication_templates (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id            UUID REFERENCES products(id) ON DELETE SET NULL,
    template_code         VARCHAR(60) NOT NULL UNIQUE,
    template_name         VARCHAR(180) NOT NULL,
    design_style          VARCHAR(100),
    default_material_type VARCHAR(100),
    default_finish_type   VARCHAR(100),
    default_labour_hours  NUMERIC(10, 2) NOT NULL DEFAULT 0.00 CHECK (default_labour_hours >= 0),
    wastage_percent       NUMERIC(5, 2) NOT NULL DEFAULT 5.00 CHECK (wastage_percent >= 0),
    formula_metadata      JSONB,
    is_active             BOOLEAN NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_products_category ON products (category_id, is_active);
CREATE INDEX idx_product_images_product ON product_images (product_id);
CREATE INDEX idx_product_specs_product ON product_specifications (product_id);
CREATE INDEX idx_fabrication_templates_product ON fabrication_templates (product_id);
