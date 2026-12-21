-- V6: AI Enquiries & Quotations Lifecycle

CREATE TABLE ai_enquiries (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    enquiry_number          VARCHAR(50) NOT NULL UNIQUE,
    customer_id             UUID NOT NULL REFERENCES customers(id),
    project_id              UUID REFERENCES customer_projects(id) ON DELETE SET NULL,
    delivery_address_id     UUID REFERENCES customer_addresses(id) ON DELETE SET NULL,
    source_channel          VARCHAR(30) NOT NULL DEFAULT 'WEB_AI_CHAT' CHECK (source_channel IN ('WEB_AI_CHAT', 'WEB_FORM', 'PORTAL_AI_CHAT', 'MOBILE_APP', 'MANUAL_ADMIN')),
    status                  VARCHAR(40) NOT NULL DEFAULT 'COLLECTING_REQUIREMENTS' CHECK (status IN ('COLLECTING_REQUIREMENTS', 'READY_FOR_PRICING', 'QUOTED', 'CLOSED', 'CANCELLED')),
    product_category_name   VARCHAR(120),
    material_preference     VARCHAR(120),
    design_preference       VARCHAR(150),
    finishing_preference    VARCHAR(150),
    installation_required   BOOLEAN,
    delivery_location_text  TEXT,
    extracted_specs         JSONB,
    is_spec_validated       BOOLEAN NOT NULL DEFAULT FALSE,
    assigned_to             UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ai_enquiry_messages (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    enquiry_id      UUID NOT NULL REFERENCES ai_enquiries(id) ON DELETE CASCADE,
    sender_role     VARCHAR(20) NOT NULL CHECK (sender_role IN ('CUSTOMER', 'ASSISTANT', 'SYSTEM', 'STAFF')),
    message_text    TEXT NOT NULL,
    structured_data JSONB,
    model_name      VARCHAR(80),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE quotations (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quotation_number         VARCHAR(50) NOT NULL UNIQUE,
    enquiry_id               UUID REFERENCES ai_enquiries(id) ON DELETE SET NULL,
    customer_id              UUID NOT NULL REFERENCES customers(id),
    project_id               UUID REFERENCES customer_projects(id) ON DELETE SET NULL,
    delivery_address_id      UUID REFERENCES customer_addresses(id) ON DELETE SET NULL,
    version_number           INTEGER NOT NULL DEFAULT 1 CHECK (version_number >= 1),
    status                   VARCHAR(40) NOT NULL DEFAULT 'DRAFT' CHECK (status IN (
                                 'DRAFT', 'PENDING_MANAGER_APPROVAL', 'REVISION_REQUIRED',
                                 'APPROVED', 'REJECTED_INTERNAL', 'CUSTOMER_CHANGE_REQUESTED',
                                 'ACCEPTED', 'REJECTED_BY_CUSTOMER', 'EXPIRED'
                             )),
    pricing_summary_mode     VARCHAR(30) NOT NULL DEFAULT 'HYBRID' CHECK (pricing_summary_mode IN ('AREA_BASED', 'MATERIAL_BASED', 'HYBRID')),
    material_cost            NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (material_cost >= 0),
    labour_cost              NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (labour_cost >= 0),
    cutting_charges          NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (cutting_charges >= 0),
    welding_charges          NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (welding_charges >= 0),
    finishing_cost           NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (finishing_cost >= 0),
    painting_cost            NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (painting_cost >= 0),
    installation_cost        NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (installation_cost >= 0),
    wastage_cost             NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (wastage_cost >= 0),
    other_charges            NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (other_charges >= 0),
    transport_cost           NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (transport_cost >= 0),
    is_transport_estimated   BOOLEAN NOT NULL DEFAULT TRUE,
    estimated_total_weight_kg NUMERIC(12, 4) NOT NULL DEFAULT 0.0000 CHECK (estimated_total_weight_kg >= 0),
    estimated_distance_km    NUMERIC(10, 2),
    subtotal_amount          NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (subtotal_amount >= 0),
    discount_amount          NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (discount_amount >= 0),
    taxable_amount           NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (taxable_amount >= 0),
    gst_rate_percent         NUMERIC(5, 2) NOT NULL DEFAULT 18.00 CHECK (gst_rate_percent >= 0),
    gst_amount               NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (gst_amount >= 0),
    total_amount             NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (total_amount >= 0),
    valid_until              DATE,
    terms_and_conditions     TEXT,
    customer_notes           TEXT,
    internal_notes           TEXT,
    rate_snapshot_json       JSONB NOT NULL DEFAULT '{}'::jsonb,
    pdf_storage_url          TEXT,
    created_by               UUID REFERENCES users(id) ON DELETE SET NULL,
    approved_by              UUID REFERENCES users(id) ON DELETE SET NULL,
    approved_at              TIMESTAMPTZ,
    customer_responded_at    TIMESTAMPTZ,
    customer_feedback        TEXT,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE quotation_items (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quotation_id        UUID NOT NULL REFERENCES quotations(id) ON DELETE CASCADE,
    product_id          UUID REFERENCES products(id) ON DELETE SET NULL,
    template_id         UUID REFERENCES fabrication_templates(id) ON DELETE SET NULL,
    item_name           VARCHAR(180) NOT NULL,
    description         TEXT,
    pricing_method      VARCHAR(30) NOT NULL CHECK (pricing_method IN ('AREA_BASED', 'MATERIAL_BASED')),
    width_ft            NUMERIC(10, 4),
    height_ft           NUMERIC(10, 4),
    area_sqft_per_unit  NUMERIC(12, 4),
    quantity            NUMERIC(12, 4) NOT NULL CHECK (quantity > 0),
    total_area_sqft     NUMERIC(12, 4),
    estimated_weight_kg NUMERIC(12, 4),
    material_preference VARCHAR(120),
    design_spec         VARCHAR(150),
    finish_spec         VARCHAR(150),
    installation_req    BOOLEAN NOT NULL DEFAULT FALSE,
    unit_rate           NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (unit_rate >= 0),
    material_cost       NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (material_cost >= 0),
    labour_cost         NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (labour_cost >= 0),
    finishing_cost      NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (finishing_cost >= 0),
    line_total          NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (line_total >= 0),
    rate_snapshot_json  JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE quotation_versions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quotation_id    UUID NOT NULL REFERENCES quotations(id) ON DELETE CASCADE,
    version_number  INTEGER NOT NULL,
    snapshot_json   JSONB NOT NULL,
    change_summary  TEXT,
    created_by      UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (quotation_id, version_number)
);

CREATE TABLE quotation_approvals (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quotation_id   UUID NOT NULL REFERENCES quotations(id) ON DELETE CASCADE,
    version_number INTEGER NOT NULL,
    decision       VARCHAR(30) NOT NULL CHECK (decision IN ('SUBMITTED', 'APPROVED', 'REVISION_REQUIRED', 'REJECTED')),
    reviewed_by    UUID REFERENCES users(id) ON DELETE SET NULL,
    comments       TEXT,
    decided_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_ai_enquiries_customer ON ai_enquiries (customer_id, status);
CREATE INDEX idx_ai_messages_enquiry ON ai_enquiry_messages (enquiry_id, created_at);
CREATE INDEX idx_quotations_customer ON quotations (customer_id, status);
CREATE INDEX idx_quotations_project ON quotations (project_id);
CREATE INDEX idx_quotation_items_quotation ON quotation_items (quotation_id);
CREATE INDEX idx_quotation_approvals_quotation ON quotation_approvals (quotation_id, decided_at DESC);
