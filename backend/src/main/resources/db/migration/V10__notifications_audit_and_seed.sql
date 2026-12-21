-- V10: Notifications, Audit Logs, System Settings & Core RBAC Seed

CREATE TABLE notifications (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category       VARCHAR(50) NOT NULL,
    title          VARCHAR(180) NOT NULL,
    message        TEXT NOT NULL,
    reference_type VARCHAR(50),
    reference_id   UUID,
    action_url     VARCHAR(255),
    is_read        BOOLEAN NOT NULL DEFAULT FALSE,
    read_at        TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE notification_preferences (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    in_app_enabled   BOOLEAN NOT NULL DEFAULT TRUE,
    push_enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    email_enabled    BOOLEAN NOT NULL DEFAULT FALSE,
    fcm_device_token TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE audit_logs (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    actor_role    VARCHAR(50),
    action        VARCHAR(100) NOT NULL,
    entity_type   VARCHAR(80) NOT NULL,
    entity_id     UUID,
    ip_address    VARCHAR(64),
    before_state  JSONB,
    after_state   JSONB,
    summary       TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE system_settings (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    setting_key   VARCHAR(100) NOT NULL UNIQUE,
    setting_value TEXT NOT NULL,
    value_type    VARCHAR(30) NOT NULL DEFAULT 'STRING' CHECK (value_type IN ('STRING', 'NUMBER', 'BOOLEAN', 'JSON')),
    category      VARCHAR(60) NOT NULL,
    description   TEXT,
    is_public     BOOLEAN NOT NULL DEFAULT FALSE,
    updated_by    UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_unread ON notifications (user_id, created_at DESC) WHERE is_read = FALSE;
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id, created_at DESC);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_user_id, created_at DESC);

-- Core RBAC Roles
INSERT INTO roles (code, name, description) VALUES
('OWNER', 'Owner', 'Complete business visibility, pricing configuration, financial reports, and system administration'),
('ADMIN', 'Admin', 'Operations administration across customers, products, inventory, quotations, orders, and deliveries'),
('MANAGER', 'Manager', 'Quotation review & approval, order confirmation, production supervision, and employee assignment'),
('ACCOUNTANT', 'Accountant', 'Invoices, cash receipts, online payment reconciliation, and GST/financial reporting'),
('STOREKEEPER', 'Storekeeper', 'Materials catalog, stock receipts, stock issues, and purchase records'),
('PRODUCTION_SUPERVISOR', 'Production Supervisor', 'Work order execution, task assignment, progress review, and quality inspection'),
('EMPLOYEE', 'Employee', 'Assigned production work orders, progress updates, and workshop photo/video uploads'),
('CUSTOMER', 'Customer', 'Personal/business profile, projects, enquiries, quotations, orders, invoices, and deliveries');

-- Core Granular Permissions
INSERT INTO permissions (code, module, description) VALUES
('DASHBOARD_ADMIN_VIEW', 'reports', 'View administrative and executive dashboard'),
('CUSTOMER_MANAGE', 'customers', 'Manage customer records and business accounts'),
('PRODUCT_MANAGE', 'products', 'Create, update, and deactivate products and categories'),
('INVENTORY_READ', 'inventory', 'View materials and stock balances'),
('INVENTORY_WRITE', 'inventory', 'Receive, adjust, allocate, and consume stock'),
('PURCHASE_MANAGE', 'purchases', 'Manage suppliers, purchase orders, and goods receipts'),
('PRICING_READ', 'pricing', 'View active pricing rules and rates'),
('PRICING_CONFIGURE', 'pricing', 'Modify material, labour, finishing, and transport rates'),
('QUOTATION_CREATE', 'quotations', 'Create and edit draft quotations'),
('QUOTATION_APPROVE', 'quotations', 'Approve, reject, or request revision on quotations'),
('ORDER_MANAGE', 'orders', 'Approve orders and assign production'),
('PRODUCTION_SUPERVISE', 'production', 'Manage work orders, task assignments, and QC inspections'),
('PRODUCTION_UPDATE_OWN', 'production', 'Update assigned production tasks and upload media'),
('INVOICE_MANAGE', 'invoices', 'Generate and adjust GST invoices'),
('PAYMENT_RECONCILE', 'payments', 'Record cash receipts, confirm payments, and reconcile ledgers'),
('DELIVERY_MANAGE', 'deliveries', 'Assign vehicles and update dispatch/delivery milestones'),
('SETTINGS_MANAGE', 'system', 'Configure company settings and user roles'),
('AUDIT_VIEW', 'audit', 'View immutable security and business audit logs');

-- Role -> Permission Mapping
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'OWNER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_ADMIN_VIEW', 'CUSTOMER_MANAGE', 'PRODUCT_MANAGE', 'INVENTORY_READ',
    'INVENTORY_WRITE', 'PURCHASE_MANAGE', 'PRICING_READ', 'QUOTATION_CREATE',
    'ORDER_MANAGE', 'PRODUCTION_SUPERVISE', 'DELIVERY_MANAGE', 'AUDIT_VIEW'
) WHERE r.code = 'ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_ADMIN_VIEW', 'CUSTOMER_MANAGE', 'INVENTORY_READ', 'PRICING_READ',
    'PRICING_CONFIGURE', 'QUOTATION_CREATE', 'QUOTATION_APPROVE', 'ORDER_MANAGE',
    'PRODUCTION_SUPERVISE', 'DELIVERY_MANAGE'
) WHERE r.code = 'MANAGER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_ADMIN_VIEW', 'INVOICE_MANAGE', 'PAYMENT_RECONCILE', 'PRICING_READ'
) WHERE r.code = 'ACCOUNTANT';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'INVENTORY_READ', 'INVENTORY_WRITE', 'PURCHASE_MANAGE'
) WHERE r.code = 'STOREKEEPER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'INVENTORY_READ', 'PRODUCTION_SUPERVISE', 'PRODUCTION_UPDATE_OWN', 'DELIVERY_MANAGE'
) WHERE r.code = 'PRODUCTION_SUPERVISOR';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'PRODUCTION_UPDATE_OWN'
) WHERE r.code = 'EMPLOYEE';

-- Configurable Official Company & System Defaults
INSERT INTO system_settings (setting_key, setting_value, value_type, category, description, is_public) VALUES
('company.name', 'Sree Selvan Industries', 'STRING', 'BRANDING', 'Official registered business name', TRUE),
('company.tagline', 'Smart Steel Fabrication & Business Management', 'STRING', 'BRANDING', 'Official application tagline', TRUE),
('company.address', '324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.', 'STRING', 'BRANDING', 'Registered workshop & dispatch address', TRUE),
('company.currency', 'INR', 'STRING', 'FINANCE', 'Primary business currency code', TRUE),
('tax.default_gst_percent', '18.00', 'NUMBER', 'FINANCE', 'Default configurable GST percentage when category override is not set', FALSE),
('quotation.default_validity_days', '15', 'NUMBER', 'QUOTATION', 'Default validity duration for newly approved quotations', FALSE),
('ui.sample_data_notice_enabled', 'true', 'BOOLEAN', 'SYSTEM', 'Show explicit sample-data notice until company confirms catalog specs', TRUE);
