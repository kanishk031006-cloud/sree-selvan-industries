-- V4: Suppliers, Purchase Orders, Goods Receipts & Supplier Payments

CREATE TABLE suppliers (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    supplier_code       VARCHAR(40) NOT NULL UNIQUE,
    company_name        VARCHAR(200) NOT NULL,
    contact_person      VARCHAR(150),
    phone               VARCHAR(20) NOT NULL,
    email               VARCHAR(255),
    gst_number          VARCHAR(20),
    address             TEXT,
    city                VARCHAR(100),
    state               VARCHAR(100),
    payment_terms_days  INTEGER NOT NULL DEFAULT 30 CHECK (payment_terms_days >= 0),
    outstanding_balance NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (outstanding_balance >= 0),
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    deleted_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE purchase_orders (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    po_number           VARCHAR(50) NOT NULL UNIQUE,
    supplier_id         UUID NOT NULL REFERENCES suppliers(id),
    order_date          DATE NOT NULL DEFAULT CURRENT_DATE,
    expected_date       DATE,
    status              VARCHAR(30) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SENT', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED')),
    subtotal_amount     NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (subtotal_amount >= 0),
    tax_amount          NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (tax_amount >= 0),
    total_amount        NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (total_amount >= 0),
    paid_amount         NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (paid_amount >= 0),
    notes               TEXT,
    created_by          UUID REFERENCES users(id) ON DELETE SET NULL,
    approved_by         UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE purchase_order_items (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    material_id       UUID NOT NULL REFERENCES materials(id),
    ordered_qty       NUMERIC(12, 4) NOT NULL CHECK (ordered_qty > 0),
    received_qty      NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (received_qty >= 0),
    unit_rate         NUMERIC(14, 2) NOT NULL CHECK (unit_rate >= 0),
    gst_percent       NUMERIC(5, 2) NOT NULL DEFAULT 18.00 CHECK (gst_percent >= 0),
    line_total        NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE goods_receipts (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    receipt_number      VARCHAR(50) NOT NULL UNIQUE,
    purchase_order_id   UUID NOT NULL REFERENCES purchase_orders(id),
    supplier_invoice_no VARCHAR(80),
    received_date       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    received_by         UUID REFERENCES users(id) ON DELETE SET NULL,
    remarks             TEXT,
    receipt_items_json  JSONB NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE supplier_payments (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_reference VARCHAR(60) NOT NULL UNIQUE,
    supplier_id       UUID NOT NULL REFERENCES suppliers(id),
    purchase_order_id UUID REFERENCES purchase_orders(id) ON DELETE SET NULL,
    amount            NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    payment_method    VARCHAR(30) NOT NULL CHECK (payment_method IN ('BANK_TRANSFER', 'UPI', 'CHEQUE', 'CASH')),
    payment_date      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    transaction_ref   VARCHAR(120),
    recorded_by       UUID REFERENCES users(id) ON DELETE SET NULL,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_purchase_orders_supplier ON purchase_orders (supplier_id, status);
CREATE INDEX idx_po_items_po ON purchase_order_items (purchase_order_id);
CREATE INDEX idx_goods_receipts_po ON goods_receipts (purchase_order_id);
CREATE INDEX idx_supplier_payments_supplier ON supplier_payments (supplier_id);
