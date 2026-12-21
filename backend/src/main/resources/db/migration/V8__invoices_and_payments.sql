-- V8: Invoices, Online/Cash Payments, Gateway Transactions & Refunds

CREATE TABLE invoices (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_number      VARCHAR(50) NOT NULL UNIQUE,
    order_id            UUID NOT NULL REFERENCES orders(id),
    customer_id         UUID NOT NULL REFERENCES customers(id),
    invoice_date        DATE NOT NULL DEFAULT CURRENT_DATE,
    due_date            DATE,
    status              VARCHAR(30) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'VOID')),
    customer_name       VARCHAR(200) NOT NULL,
    customer_address    TEXT NOT NULL,
    customer_gst        VARCHAR(20),
    material_cost       NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (material_cost >= 0),
    labour_cost         NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (labour_cost >= 0),
    finishing_cost      NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (finishing_cost >= 0),
    transport_cost      NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (transport_cost >= 0),
    other_charges       NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (other_charges >= 0),
    subtotal_amount     NUMERIC(14, 2) NOT NULL CHECK (subtotal_amount >= 0),
    discount_amount     NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (discount_amount >= 0),
    adjustment_amount   NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    gst_rate_percent    NUMERIC(5, 2) NOT NULL DEFAULT 18.00 CHECK (gst_rate_percent >= 0),
    cgst_amount         NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (cgst_amount >= 0),
    sgst_amount         NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (sgst_amount >= 0),
    igst_amount         NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (igst_amount >= 0),
    total_gst_amount    NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (total_gst_amount >= 0),
    total_amount        NUMERIC(14, 2) NOT NULL CHECK (total_amount >= 0),
    advance_paid        NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (advance_paid >= 0),
    total_paid          NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (total_paid >= 0),
    outstanding_balance NUMERIC(14, 2) NOT NULL CHECK (outstanding_balance >= 0),
    payment_terms       TEXT,
    pdf_storage_url     TEXT,
    created_by          UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE invoice_items (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_id   UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    item_name    VARCHAR(180) NOT NULL,
    description  TEXT,
    hsn_sac_code VARCHAR(20),
    quantity     NUMERIC(12, 4) NOT NULL CHECK (quantity > 0),
    unit_price   NUMERIC(14, 2) NOT NULL CHECK (unit_price >= 0),
    gst_percent  NUMERIC(5, 2) NOT NULL DEFAULT 18.00 CHECK (gst_percent >= 0),
    tax_amount   NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (tax_amount >= 0),
    line_total   NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE payments (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_reference VARCHAR(60) NOT NULL UNIQUE,
    invoice_id        UUID NOT NULL REFERENCES invoices(id),
    order_id          UUID NOT NULL REFERENCES orders(id),
    customer_id       UUID NOT NULL REFERENCES customers(id),
    payment_type      VARCHAR(30) NOT NULL CHECK (payment_type IN ('ADVANCE', 'PARTIAL', 'FULL', 'ADJUSTMENT')),
    payment_method    VARCHAR(30) NOT NULL CHECK (payment_method IN ('RAZORPAY_UPI', 'RAZORPAY_CARD', 'RAZORPAY_NETBANKING', 'CASH', 'BANK_TRANSFER')),
    amount            NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    currency          VARCHAR(10) NOT NULL DEFAULT 'INR',
    status            VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CONFIRMED', 'FAILED', 'REFUNDED', 'PARTIALLY_REFUNDED')),
    paid_at           TIMESTAMPTZ,
    verified_by       UUID REFERENCES users(id) ON DELETE SET NULL,
    notes             TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE payment_transactions (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id            UUID NOT NULL REFERENCES payments(id) ON DELETE CASCADE,
    gateway_name          VARCHAR(40) NOT NULL DEFAULT 'RAZORPAY',
    gateway_order_id      VARCHAR(100),
    gateway_payment_id    VARCHAR(100) UNIQUE,
    gateway_event_id      VARCHAR(120) UNIQUE,
    idempotency_key       VARCHAR(120) NOT NULL UNIQUE,
    signature_verified    BOOLEAN NOT NULL DEFAULT FALSE,
    status                VARCHAR(40) NOT NULL,
    raw_payload           JSONB,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE cash_receipts (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    receipt_number   VARCHAR(50) NOT NULL UNIQUE,
    payment_id       UUID NOT NULL UNIQUE REFERENCES payments(id) ON DELETE CASCADE,
    amount_received  NUMERIC(14, 2) NOT NULL CHECK (amount_received > 0),
    received_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    collected_by     UUID NOT NULL REFERENCES users(id),
    confirmed_by     UUID REFERENCES users(id) ON DELETE SET NULL,
    confirmed_at     TIMESTAMPTZ,
    pdf_storage_url  TEXT,
    remarks          TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE refunds (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    refund_reference  VARCHAR(60) NOT NULL UNIQUE,
    payment_id        UUID NOT NULL REFERENCES payments(id),
    gateway_refund_id VARCHAR(100),
    amount            NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    reason            TEXT NOT NULL,
    status            VARCHAR(30) NOT NULL DEFAULT 'INITIATED' CHECK (status IN ('INITIATED', 'PROCESSED', 'FAILED')),
    processed_by      UUID REFERENCES users(id) ON DELETE SET NULL,
    processed_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_invoices_order ON invoices (order_id);
CREATE INDEX idx_invoices_customer_status ON invoices (customer_id, status);
CREATE INDEX idx_payments_invoice ON payments (invoice_id, status);
CREATE INDEX idx_payments_customer ON payments (customer_id, created_at DESC);
CREATE INDEX idx_payment_tx_gateway_order ON payment_transactions (gateway_order_id);
