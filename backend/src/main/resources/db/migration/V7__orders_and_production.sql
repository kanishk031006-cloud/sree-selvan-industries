-- V7: Orders, Material Allocations/Consumption, Work Orders & Production Tracking

CREATE TABLE orders (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number              VARCHAR(50) NOT NULL UNIQUE,
    quotation_id              UUID NOT NULL UNIQUE REFERENCES quotations(id),
    customer_id               UUID NOT NULL REFERENCES customers(id),
    project_id                UUID REFERENCES customer_projects(id) ON DELETE SET NULL,
    delivery_address_id       UUID REFERENCES customer_addresses(id) ON DELETE SET NULL,
    status                    VARCHAR(40) NOT NULL DEFAULT 'ORDER_CONFIRMED' CHECK (status IN (
                                  'ORDER_CONFIRMED', 'PENDING_APPROVAL', 'MATERIAL_PREPARATION',
                                  'CUTTING', 'WELDING', 'FINISHING', 'QUALITY_CHECKING',
                                  'PRODUCTION_COMPLETED', 'READY_FOR_DELIVERY',
                                  'DISPATCHED', 'DELIVERED', 'COMPLETED', 'CANCELLED'
                              )),
    order_date                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expected_delivery_date    DATE,
    actual_completion_date    TIMESTAMPTZ,
    subtotal_amount           NUMERIC(14, 2) NOT NULL CHECK (subtotal_amount >= 0),
    discount_amount           NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (discount_amount >= 0),
    gst_amount                NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (gst_amount >= 0),
    total_amount              NUMERIC(14, 2) NOT NULL CHECK (total_amount >= 0),
    accepted_quotation_snapshot JSONB NOT NULL,
    customer_notes            TEXT,
    approved_by               UUID REFERENCES users(id) ON DELETE SET NULL,
    approved_at               TIMESTAMPTZ,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE order_items (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id           UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    quotation_item_id  UUID REFERENCES quotation_items(id) ON DELETE SET NULL,
    product_id         UUID REFERENCES products(id) ON DELETE SET NULL,
    item_name          VARCHAR(180) NOT NULL,
    description        TEXT,
    width_ft           NUMERIC(10, 4),
    height_ft          NUMERIC(10, 4),
    quantity           NUMERIC(12, 4) NOT NULL CHECK (quantity > 0),
    estimated_weight_kg NUMERIC(12, 4),
    line_total         NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0),
    spec_snapshot_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE work_orders (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    work_order_number   VARCHAR(50) NOT NULL UNIQUE,
    order_id            UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    supervisor_id       UUID REFERENCES employees(id) ON DELETE SET NULL,
    current_stage       VARCHAR(40) NOT NULL DEFAULT 'ORDER_CONFIRMED' CHECK (current_stage IN (
                            'ORDER_CONFIRMED', 'MATERIAL_PREPARATION', 'CUTTING',
                            'WELDING', 'FINISHING', 'QUALITY_CHECKING',
                            'PRODUCTION_COMPLETED', 'READY_FOR_DELIVERY'
                        )),
    progress_percent    INTEGER NOT NULL DEFAULT 0 CHECK (progress_percent >= 0 AND progress_percent <= 100),
    planned_start_date  DATE,
    planned_end_date    DATE,
    actual_start_at     TIMESTAMPTZ,
    actual_end_at       TIMESTAMPTZ,
    work_instructions   TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE material_allocations (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id      UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    work_order_id UUID REFERENCES work_orders(id) ON DELETE SET NULL,
    material_id   UUID NOT NULL REFERENCES materials(id),
    allocated_qty NUMERIC(12, 4) NOT NULL CHECK (allocated_qty > 0),
    consumed_qty  NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (consumed_qty >= 0),
    released_qty  NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (released_qty >= 0),
    status        VARCHAR(30) NOT NULL DEFAULT 'RESERVED' CHECK (status IN ('RESERVED', 'PARTIALLY_CONSUMED', 'CONSUMED', 'RELEASED')),
    allocated_by  UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE material_consumption (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id      UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    work_order_id UUID REFERENCES work_orders(id) ON DELETE SET NULL,
    material_id   UUID NOT NULL REFERENCES materials(id),
    consumed_qty  NUMERIC(12, 4) NOT NULL CHECK (consumed_qty > 0),
    wastage_qty   NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (wastage_qty >= 0),
    recorded_by   UUID REFERENCES users(id) ON DELETE SET NULL,
    recorded_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE production_tasks (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    work_order_id       UUID NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    stage_name          VARCHAR(40) NOT NULL,
    task_title          VARCHAR(180) NOT NULL,
    task_description    TEXT,
    sequence_order      INTEGER NOT NULL DEFAULT 1,
    status              VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'BLOCKED', 'COMPLETED')),
    planned_end_date    DATE,
    actual_completed_at TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE employee_assignments (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id      UUID NOT NULL REFERENCES production_tasks(id) ON DELETE CASCADE,
    employee_id  UUID NOT NULL REFERENCES employees(id),
    assigned_by  UUID REFERENCES users(id) ON DELETE SET NULL,
    assigned_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status       VARCHAR(30) NOT NULL DEFAULT 'ASSIGNED' CHECK (status IN ('ASSIGNED', 'ACTIVE', 'COMPLETED', 'REASSIGNED')),
    notes        TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE work_updates (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    work_order_id UUID NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    task_id       UUID REFERENCES production_tasks(id) ON DELETE SET NULL,
    stage_name    VARCHAR(40) NOT NULL,
    progress_pct  INTEGER CHECK (progress_pct >= 0 AND progress_pct <= 100),
    notes         TEXT NOT NULL,
    updated_by    UUID NOT NULL REFERENCES users(id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE work_media (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    work_order_id     UUID NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    work_update_id    UUID REFERENCES work_updates(id) ON DELETE SET NULL,
    media_type        VARCHAR(20) NOT NULL CHECK (media_type IN ('IMAGE', 'VIDEO', 'DOCUMENT')),
    storage_provider  VARCHAR(30) NOT NULL DEFAULT 'S3',
    storage_key       VARCHAR(255) NOT NULL,
    media_url         TEXT NOT NULL,
    mime_type         VARCHAR(100) NOT NULL,
    file_size_bytes   BIGINT NOT NULL CHECK (file_size_bytes > 0),
    caption           VARCHAR(255),
    customer_visible  BOOLEAN NOT NULL DEFAULT FALSE,
    approved_by       UUID REFERENCES users(id) ON DELETE SET NULL,
    uploaded_by       UUID NOT NULL REFERENCES users(id),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE quality_inspections (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    work_order_id    UUID NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    inspector_id     UUID NOT NULL REFERENCES employees(id),
    result           VARCHAR(30) NOT NULL CHECK (result IN ('PASSED', 'FAILED_REWORK', 'CONDITIONAL_PASS')),
    checklist_json   JSONB NOT NULL DEFAULT '{}'::jsonb,
    remarks          TEXT,
    inspected_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_orders_customer ON orders (customer_id, status);
CREATE INDEX idx_orders_project ON orders (project_id);
CREATE INDEX idx_order_items_order ON order_items (order_id);
CREATE INDEX idx_work_orders_order ON work_orders (order_id);
CREATE INDEX idx_material_allocations_order ON material_allocations (order_id);
CREATE INDEX idx_material_consumption_order ON material_consumption (order_id);
CREATE INDEX idx_production_tasks_wo ON production_tasks (work_order_id, sequence_order);
CREATE INDEX idx_employee_assignments_emp ON employee_assignments (employee_id, status);
CREATE INDEX idx_work_media_wo_visible ON work_media (work_order_id, customer_visible);
