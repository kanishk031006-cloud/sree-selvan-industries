-- V9: Fleet Vehicles, Route Calculations & Delivery Tracking

CREATE TABLE vehicles (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    registration_number VARCHAR(40) NOT NULL UNIQUE,
    vehicle_type        VARCHAR(60) NOT NULL,
    model_name          VARCHAR(120),
    capacity_kg         NUMERIC(12, 2) NOT NULL CHECK (capacity_kg > 0),
    driver_name         VARCHAR(150),
    driver_phone        VARCHAR(20),
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE delivery_routes (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dispatch_address     TEXT NOT NULL,
    delivery_address     TEXT NOT NULL,
    distance_km          NUMERIC(10, 2) NOT NULL CHECK (distance_km >= 0),
    calculation_method   VARCHAR(50) NOT NULL DEFAULT 'GOOGLE_MAPS_DISTANCE_MATRIX',
    estimated_duration_m INTEGER,
    route_metadata_json  JSONB,
    calculated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE deliveries (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    delivery_number         VARCHAR(50) NOT NULL UNIQUE,
    order_id                UUID NOT NULL REFERENCES orders(id),
    customer_id             UUID NOT NULL REFERENCES customers(id),
    customer_address_id     UUID REFERENCES customer_addresses(id) ON DELETE SET NULL,
    vehicle_id              UUID REFERENCES vehicles(id) ON DELETE SET NULL,
    route_id                UUID REFERENCES delivery_routes(id) ON DELETE SET NULL,
    transport_rate_id       UUID REFERENCES transport_rates(id) ON DELETE SET NULL,
    assigned_driver_emp_id  UUID REFERENCES employees(id) ON DELETE SET NULL,
    delivery_person_name    VARCHAR(150),
    delivery_person_phone   VARCHAR(20),
    status                  VARCHAR(40) NOT NULL DEFAULT 'PENDING_DISPATCH' CHECK (status IN (
                                'PENDING_DISPATCH', 'READY_FOR_DISPATCH', 'DISPATCHED',
                                'OUT_FOR_DELIVERY', 'DELIVERED', 'DELIVERY_EXCEPTION'
                            )),
    estimated_weight_kg     NUMERIC(12, 4),
    final_dispatch_weight_kg NUMERIC(12, 4),
    final_transport_amount  NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (final_transport_amount >= 0),
    transport_calc_snapshot JSONB,
    dispatch_date           TIMESTAMPTZ,
    expected_delivery_date  DATE,
    actual_delivery_date    TIMESTAMPTZ,
    delivery_notes          TEXT,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE delivery_status_history (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    delivery_id UUID NOT NULL REFERENCES deliveries(id) ON DELETE CASCADE,
    status      VARCHAR(40) NOT NULL,
    notes       TEXT,
    changed_by  UUID REFERENCES users(id) ON DELETE SET NULL,
    changed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE delivery_confirmations (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    delivery_id        UUID NOT NULL UNIQUE REFERENCES deliveries(id) ON DELETE CASCADE,
    received_by_name   VARCHAR(150) NOT NULL,
    received_by_phone  VARCHAR(20),
    proof_photo_url    TEXT,
    signature_url      TEXT,
    otp_verified       BOOLEAN NOT NULL DEFAULT FALSE,
    confirmed_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    confirmed_by       UUID REFERENCES users(id) ON DELETE SET NULL,
    remarks            TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_deliveries_order ON deliveries (order_id);
CREATE INDEX idx_deliveries_customer_status ON deliveries (customer_id, status);
CREATE INDEX idx_delivery_history_delivery ON delivery_status_history (delivery_id, changed_at DESC);
