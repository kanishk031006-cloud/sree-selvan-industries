-- V1: Identity, RBAC, Customers, Employees, Addresses & Projects

CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255) UNIQUE,
    phone           VARCHAR(20) NOT NULL UNIQUE,
    password_hash   VARCHAR(255),
    full_name       VARCHAR(150) NOT NULL,
    user_type       VARCHAR(30) NOT NULL CHECK (user_type IN ('INTERNAL', 'CUSTOMER')),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED', 'PENDING_VERIFICATION')),
    email_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    phone_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at   TIMESTAMPTZ,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    deleted_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(50) NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    is_system   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE permissions (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(100) NOT NULL UNIQUE,
    module      VARCHAR(50) NOT NULL,
    description TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE user_roles (
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id     UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id       UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    device_info VARCHAR(255),
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE customers (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id               UUID UNIQUE REFERENCES users(id) ON DELETE SET NULL,
    customer_code         VARCHAR(40) NOT NULL UNIQUE,
    customer_type         VARCHAR(30) NOT NULL CHECK (customer_type IN ('INDIVIDUAL', 'BUSINESS')),
    is_guest              BOOLEAN NOT NULL DEFAULT FALSE,
    full_name             VARCHAR(150) NOT NULL,
    business_name         VARCHAR(200),
    customer_category     VARCHAR(60),
    email                 VARCHAR(255),
    phone                 VARCHAR(20) NOT NULL,
    alternate_phone       VARCHAR(20),
    gst_number            VARCHAR(20),
    pan_number            VARCHAR(20),
    has_custom_pricing    BOOLEAN NOT NULL DEFAULT FALSE,
    outstanding_balance   NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (outstanding_balance >= 0),
    notes                 TEXT,
    is_active             BOOLEAN NOT NULL DEFAULT TRUE,
    deleted_at            TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE employees (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    employee_code   VARCHAR(40) NOT NULL UNIQUE,
    designation     VARCHAR(100) NOT NULL,
    department      VARCHAR(80) NOT NULL,
    skill_set       TEXT,
    joining_date    DATE NOT NULL,
    daily_wage_rate NUMERIC(12, 2) NOT NULL DEFAULT 0.00 CHECK (daily_wage_rate >= 0),
    is_available    BOOLEAN NOT NULL DEFAULT TRUE,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    deleted_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE customer_addresses (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id    UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    label          VARCHAR(80) NOT NULL,
    address_type   VARCHAR(30) NOT NULL DEFAULT 'DELIVERY' CHECK (address_type IN ('BILLING', 'DELIVERY', 'SITE', 'BOTH')),
    contact_name   VARCHAR(150),
    contact_phone  VARCHAR(20),
    line1          VARCHAR(255) NOT NULL,
    line2          VARCHAR(255),
    landmark       VARCHAR(150),
    city           VARCHAR(100) NOT NULL,
    district       VARCHAR(100),
    state          VARCHAR(100) NOT NULL DEFAULT 'Tamil Nadu',
    postal_code    VARCHAR(15) NOT NULL,
    country        VARCHAR(80) NOT NULL DEFAULT 'India',
    latitude       NUMERIC(10, 7),
    longitude      NUMERIC(10, 7),
    is_default     BOOLEAN NOT NULL DEFAULT FALSE,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE customer_projects (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id       UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    project_code      VARCHAR(40) NOT NULL UNIQUE,
    project_name      VARCHAR(200) NOT NULL,
    project_type      VARCHAR(80),
    site_address_id   UUID REFERENCES customer_addresses(id) ON DELETE SET NULL,
    site_engineer     VARCHAR(150),
    site_phone        VARCHAR(20),
    expected_start    DATE,
    expected_end      DATE,
    status            VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('PLANNING', 'ACTIVE', 'ON_HOLD', 'COMPLETED', 'CANCELLED')),
    notes             TEXT,
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_phone ON users (phone);
CREATE INDEX idx_users_email ON users (email);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);
CREATE INDEX idx_customers_phone ON customers (phone);
CREATE INDEX idx_customers_type ON customers (customer_type, is_active);
CREATE INDEX idx_customer_addresses_customer ON customer_addresses (customer_id);
CREATE INDEX idx_customer_projects_customer ON customer_projects (customer_id);
CREATE INDEX idx_employees_department ON employees (department, is_active);
