-- V12: Dual-Unit (KG & Sq.ft./Running Feet/Piece) Catalog & Material Pricing Extensions

ALTER TABLE materials
    ADD COLUMN IF NOT EXISTS material_family VARCHAR(40),
    ADD COLUMN IF NOT EXISTS selling_rate NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (selling_rate >= 0),
    ADD COLUMN IF NOT EXISTS selling_unit VARCHAR(30) NOT NULL DEFAULT 'KG';

ALTER TABLE products
    ADD COLUMN IF NOT EXISTS material_type VARCHAR(60),
    ADD COLUMN IF NOT EXISTS size_spec VARCHAR(120),
    ADD COLUMN IF NOT EXISTS thickness_mm NUMERIC(8, 3),
    ADD COLUMN IF NOT EXISTS price_unit VARCHAR(40) NOT NULL DEFAULT 'SQFT',
    ADD COLUMN IF NOT EXISTS purchase_price NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (purchase_price >= 0),
    ADD COLUMN IF NOT EXISTS selling_price NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (selling_price >= 0),
    ADD COLUMN IF NOT EXISTS price_per_kg NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (price_per_kg >= 0),
    ADD COLUMN IF NOT EXISTS price_per_sqft NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (price_per_sqft >= 0),
    ADD COLUMN IF NOT EXISTS catalog_group VARCHAR(30) NOT NULL DEFAULT 'FINISHED',
    ADD COLUMN IF NOT EXISTS stock_quantity NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (stock_quantity >= 0);

ALTER TABLE quotation_items DROP CONSTRAINT IF EXISTS quotation_items_pricing_method_check;
ALTER TABLE quotation_items
    ADD CONSTRAINT quotation_items_pricing_method_check CHECK (pricing_method IN ('AREA_BASED', 'MATERIAL_BASED', 'HYBRID'));
