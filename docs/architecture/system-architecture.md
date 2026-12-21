# Sree Selvan Industries — System Architecture

**Application Name:** Sree Selvan Industries  
**Tagline:** Smart Steel Fabrication & Business Management  
**Company Address:** 324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.

---

## 1. Architectural Overview

The **Sree Selvan Industries** platform is a modular-monolith, API-first enterprise business management system designed for daily steel fabrication operations across B2C (individual homeowners), B2B (civil engineers, contractors, builders), and internal workshop/office teams.

### Core Architectural Principles

1. **Single Source of Business Truth (Backend Authority)**
   - All domain validation, deterministic area-based and material-based pricing, transportation weight × distance calculations, GST calculations, inventory reservations, quotation approval gates, order state transitions, and payment webhook verifications execute exclusively inside Spring Boot backend services.
   - Frontend web (React + TypeScript) and future mobile (Flutter + Dart) clients are thin presentation layers consuming the exact same versioned REST (`/api/v1/**`) and STOMP/WebSocket (`/ws`) interfaces.

2. **Modular Monolith with Strict Domain Boundaries**
   - Code is partitioned by business capability under `com.sreeselvanindustries.<module>`, with each module owning its `controller`, `service`, `repository`, `entity`, `dto`, `mapper`, `validator`, and exception contracts.
   - Cross-module collaboration uses service interfaces or domain events rather than arbitrary cross-module table mutation.

3. **Transactional & Concurrency Safety**
   - Monetary values use PostgreSQL `NUMERIC(14, 2)` and Java `BigDecimal` (scale 2/4, `RoundingMode.HALF_UP`)—never `float` or `double`.
   - Stock mutations (`available_stock`, `reserved_stock`, `consumed_stock`) use pessimistic locking / atomic conditional updates inside `@Transactional` boundaries, accompanied by immutable `stock_transactions` ledger rows.
   - Quotations preserve immutable rate and line-item snapshots plus version history so subsequent master-rate edits never retroactively alter approved quotations.
   - Online payments require server-side Razorpay signature + API verification and idempotency keys.

4. **AI Isolation Guardrail**
   - The LLM integration (`aiquotation` module) acts strictly as a structured requirement-gathering conversational assistant (extracting product category, dimensions, quantity, material preference, finishing, installation flag, delivery location, and follow-up clarifications).
   - The AI layer is architecturally prohibited from returning calculated prices, steel weights, material quantities, labour rates, transport charges, or GST totals. Every structured requirement payload is validated and routed to the deterministic backend `pricing` engine and mandatory manager approval queue.

5. **Security & Multi-Role Access**
   - Stateless JWT access tokens + rotating refresh tokens via Spring Security 6.
   - Dual-layer RBAC: role/permission authorities (`OWNER`, `ADMIN`, `MANAGER`, `ACCOUNTANT`, `STOREKEEPER`, `PRODUCTION_SUPERVISOR`, `EMPLOYEE`, `CUSTOMER`) plus resource-level ownership checks (e.g., customers can access only their own projects/orders; guest tracking requires `orderNumber` + verified phone challenge; employees access only assigned work orders).

---

## 2. High-Level System Architecture Diagram

```mermaid
flowchart TB
    subgraph Clients["Client Applications"]
        WEB["React 19 + TypeScript + Vite SPA\n(Public Site, Admin, Customer, Employee Portals)"]
        MOBILE["Future Flutter Mobile App\n(Android / Dart)"]
    end

    subgraph Edge["Reverse Proxy & Transport"]
        NGINX["Nginx / TLS Termination\nHTTPS, Gzip, Static Assets, /api & /ws Proxy"]
    end

    subgraph Backend["Spring Boot 3.4 Modular Monolith (Java 21)"]
        SEC["Spring Security + JWT Filter\nRBAC & Resource Ownership Guards"]
        API["Versioned REST Controllers\n/api/v1/** + OpenAPI/Swagger"]
        WS["WebSocket / STOMP Broker\n/ws (Real-time Production & Alerts)"]

        subgraph CoreModules["Core Business Modules"]
            AUTH["auth · users · audit"]
            CRM["customers · projects · employees"]
            CAT["products · inventory · suppliers · purchases"]
            PRICE["pricing (Area + BOM) · transport · aiquotation"]
            ORDER["quotations · orders · production"]
            FIN["invoices · payments · deliveries · notifications · reports"]
        end

        PDF["Apache PDFBox / OpenPDF\nQuotations, Invoices, Cash Receipts"]
    end

    subgraph Data["Persistence & Migration"]
        PG[("PostgreSQL 18\nNormalized Relational Schema\nACID + Row Locks + Indexes")]
        FLY["Flyway Migrations\nVersioned DDL & Seed Data"]
    end

    subgraph External["External Service Integrations"]
        LLM["LLM API\nConversational Requirement Extraction"]
        RZP["Razorpay Gateway + Webhooks\nUPI / GPay / PhonePe / Cards"]
        MAPS["Google Maps / Routing API\nRoad Distance Calculation"]
        S3["AWS S3 / Cloudinary\nProduct & Production Photos/Videos"]
        FCM["Firebase Cloud Messaging\nMobile & Web Push Alerts"]
    end

    WEB -->|HTTPS REST + WSS| NGINX
    MOBILE -->|HTTPS REST + WSS| NGINX
    NGINX --> SEC
    SEC --> API
    SEC --> WS
    API --> CoreModules
    WS --> CoreModules
    CoreModules --> PDF
    CoreModules --> PG
    FLY -->|Schema Versioning| PG

    PRICE -->|Prompt + JSON Schema| LLM
    PRICE -->|Dispatch -> Delivery Route| MAPS
    FIN -->|Create Order / Verify Signature| RZP
    ORDER -->|Presigned Upload / Media URLs| S3
    CAT -->|Product Images| S3
    FIN -->|Push Notifications| FCM
```

---

## 3. End-to-End Request & Event Flow

```mermaid
sequenceDiagram
    autonumber
    actor C as Customer (Web / Future App)
    participant UI as React SPA
    participant API as Spring Boot REST API
    participant AI as AI Quotation Service
    participant LLM as External LLM API
    participant PE as Deterministic Pricing Engine
    participant DB as PostgreSQL 18
    actor M as Manager

    C->>UI: Describes fabrication need ("10ft x 7ft steel gate")
    UI->>API: POST /api/v1/ai-quotations/sessions/{id}/messages
    API->>AI: Append customer message & inspect missing specs
    AI->>LLM: Extract structured JSON fields / next clarifying question
    LLM-->>AI: Structured attributes (no prices/weights allowed)
    AI->>DB: Persist ai_enquiry_messages & structured draft
    AI-->>UI: Ask missing specs (material, design, finish, install, address)
    C->>UI: Confirms complete specifications & delivery address
    UI->>API: POST /api/v1/ai-quotations/sessions/{id}/submit
    API->>PE: Calculate material/area, labour, transport, GST
    PE->>DB: Read approved rates & create draft quotation + rate snapshot
    API-->>M: WebSocket notification -> Pending Manager Review
    M->>UI: Reviews & approves quotation
    UI->>API: POST /api/v1/quotations/{id}/approve
    API->>DB: Lock quotation status = APPROVED & generate PDF
    API-->>C: Notification + Customer Portal Quotation View
```

---

## 4. Monorepo Folder Structure

```text
sree-selvan-industries/
├── frontend/
│   ├── public/                      # Static icons, manifest, robots
│   ├── src/
│   │   ├── api/                     # Axios instance, interceptors, typed API clients
│   │   ├── assets/                  # Brand marks & local visual assets
│   │   ├── components/
│   │   │   ├── ui/                  # shadcn/ui + Radix primitives (Button, Card, Dialog, Table...)
│   │   │   ├── common/              # BrandLogo, EmptyState, LoadingSkeletons, StatusBadge
│   │   │   └── dashboard/           # StatCard, PageHeader, DataTable, ChartContainer
│   │   ├── contexts/                # AuthContext, SidebarContext, Theme/Notification hooks
│   │   ├── features/                # Feature modules aligned with backend domains
│   │   ├── hooks/                   # Reusable React hooks (debounce, media query, disclosure)
│   │   ├── layouts/                 # PublicLayout, DashboardLayout, CustomerLayout, EmployeeLayout
│   │   ├── pages/                   # Route pages (Public, Admin, Customer, Employee, Auth)
│   │   ├── routes/                  # Route definitions & role guard wrappers
│   │   ├── schemas/                 # Zod validation schemas
│   │   ├── services/                # TanStack Query helpers & formatting services
│   │   ├── styles/                  # Tailwind v4 / CSS custom properties & industrial palette
│   │   ├── types/                   # Shared TypeScript interfaces and API envelope types
│   │   ├── utils/                   # Currency (INR), date, className (`cn`) utilities
│   │   ├── App.tsx
│   │   └── main.tsx
│   ├── index.html
│   ├── package.json
│   ├── tsconfig.json
│   └── vite.config.ts
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/sreeselvanindustries/
│   │   │   │   ├── SreeSelvanIndustriesApplication.java
│   │   │   │   ├── common/          # BaseEntity, ApiResponse, PageResponse, Exceptions
│   │   │   │   ├── config/          # CORS, OpenAPI, WebSocket, Jackson, Auditing
│   │   │   │   ├── security/        # Spring Security filter chain & JWT scaffolding
│   │   │   │   ├── system/          # System settings, health & platform info API
│   │   │   │   ├── auth/            # Authentication & refresh token module (Phase 2)
│   │   │   │   ├── users/           # Users, roles, permissions (Phase 2)
│   │   │   │   ├── customers/       # B2C/B2B customers & addresses (Phase 2)
│   │   │   │   ├── employees/       # Staff profiles & skill assignments (Phase 2)
│   │   │   │   ├── projects/        # Contractor/engineer projects (Phase 2)
│   │   │   │   ├── products/        # Categories, products, specs, templates (Phase 3)
│   │   │   │   ├── inventory/       # Materials, stock ledger, allocations (Phase 3)
│   │   │   │   ├── suppliers/       # Suppliers & balances (Phase 3)
│   │   │   │   ├── purchases/       # POs, goods receipts, supplier payments (Phase 3)
│   │   │   │   ├── pricing/         # Area/BOM/labour/transport rate engine (Phase 4)
│   │   │   │   ├── aiquotation/     # Conversational AI assistant (Phase 4)
│   │   │   │   ├── quotations/      # Quotation lifecycle, versions, PDFs (Phase 4)
│   │   │   │   ├── orders/          # Order creation & material checks (Phase 5)
│   │   │   │   ├── production/      # Work orders, tasks, media, QC (Phase 5)
│   │   │   │   ├── invoices/        # GST invoicing & PDFs (Phase 6)
│   │   │   │   ├── payments/        # Razorpay webhooks, UPI & cash receipts (Phase 6)
│   │   │   │   ├── deliveries/      # Dispatch, routes, POD tracking (Phase 7)
│   │   │   │   ├── notifications/   # WebSocket + FCM + in-app inbox (Phase 8)
│   │   │   │   ├── reports/         # Executive, inventory & GST exports (Phase 8)
│   │   │   │   └── audit/           # Immutable domain audit trail (Phase 1+2)
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       ├── application-dev.yml
│   │   │       ├── application-prod.yml
│   │   │       └── db/migration/    # Flyway SQL migrations (V1..V10)
│   │   └── test/
│   │       ├── java/com/sreeselvanindustries/
│   │       └── resources/
│   └── pom.xml
├── database/
│   ├── documentation/               # ER diagrams & schema reference
│   └── sample-data/                 # Development seed notes
├── docs/
│   ├── architecture/                # System architecture & diagrams
│   ├── database/                    # Database design & conventions
│   ├── api/                         # API module design
│   ├── workflows/                   # End-to-end business workflow diagrams
│   └── setup/                       # Dev environment & UI design system guides
├── deployment/
│   ├── docker/                      # Backend & Frontend Dockerfiles
│   └── nginx/                       # Reverse proxy configuration
├── docker-compose.yml
├── .env.example
└── README.md
```

---

## 5. Cross-Cutting Technical Standards

| Concern | Decision | Rationale |
|---|---|---|
| Primary Keys | `UUID` (`gen_random_uuid()`) | Safe for distributed clients, offline prep, avoids sequential ID enumeration |
| Money & Measurements | `NUMERIC(14,2)` / `NUMERIC(12,4)` (`BigDecimal`) | Zero floating-point drift in steel weight, GST, and INR invoices |
| Timestamps | `TIMESTAMPTZ` stored in UTC | Consistent auditability across server, browser, and mobile clients |
| API Contract | Envelope `{ success, message, data, timestamp, traceId }` | Predictable client parsing across React & Flutter |
| Error Handling | RFC-style structured error payload + validation field map | Clear form error binding without leaking stack traces |
| Real-Time Updates | Spring WebSocket STOMP (`/ws`, `/topic/...`, `/user/queue/...`) | Live dashboard updates for production milestones, approvals, and alerts |
| Documentation | Springdoc OpenAPI 3 (`/swagger-ui.html`, `/v3/api-docs`) | Always-synced contract for web & Flutter teams |
