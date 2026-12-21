# Sree Selvan Industries — REST API & WebSocket Module Design

All endpoints are versioned under `/api/v1` and documented via OpenAPI 3 (`/swagger-ui.html`, `/v3/api-docs`).  
Standard API envelope:
```json
{
  "success": true,
  "message": "Operation completed",
  "data": {},
  "timestamp": "2026-12-10T03:30:00Z",
  "traceId": "uuid"
}
```

---

## Module Endpoints Map

| Module | Base Path | Key Responsibilities | Primary Roles |
|---|---|---|---|
| **System** | `/api/v1/system` | Health check, DB/Flyway status, public company profile & branding metadata | Public (`health`/`public-config`), Owner/Admin (`settings`) |
| **Auth** | `/api/v1/auth` | Login, registration, JWT refresh, logout, guest enquiry linking verification | Public + Authenticated |
| **Users & RBAC** | `/api/v1/users` | Staff account provisioning, role assignment, permission matrix | Owner, Admin |
| **Customers** | `/api/v1/customers` | B2C/B2B profiles, guest records, addresses, notes, outstanding balance | Owner, Admin, Manager, Customer (self) |
| **Projects** | `/api/v1/projects` | Contractor/engineer multi-project workspaces & site addresses | Owner, Admin, Manager, Customer (self) |
| **Employees** | `/api/v1/employees` | Employee profiles, skills, availability, assigned workload | Owner, Admin, Manager, Supervisor, Employee (self) |
| **Products** | `/api/v1/products` | Public catalog, categories, images, specs, fabrication templates | Public (read active), Owner/Admin (write) |
| **Inventory** | `/api/v1/inventory` | Materials, real-time stock balances, stock adjustments, transaction ledger, low-stock alerts | Owner, Admin, Storekeeper, Supervisor (read) |
| **Suppliers** | `/api/v1/suppliers` | Supplier profiles, purchase history, supplier ledger balances | Owner, Admin, Storekeeper, Accountant |
| **Purchases** | `/api/v1/purchases` | Purchase orders, goods receipt stock-in, purchase invoice & supplier payments | Owner, Admin, Storekeeper, Accountant |
| **Pricing** | `/api/v1/pricing` | Material/labour/finishing/transport rate CRUD, rate history, deterministic quote calculator | Owner, Manager (full), Admin (read) |
| **AI Quotation** | `/api/v1/ai-quotations` | Conversational LLM requirement extraction, validation, conversion to draft quotation | Public / Customer / Admin / Manager |
| **Quotations** | `/api/v1/quotations` | Draft management, revision versions, mandatory manager approval, PDF export, customer accept/reject | Manager, Admin, Owner, Customer (own) |
| **Orders** | `/api/v1/orders` | Atomic quotation-to-order conversion, guest verified tracking (`orderNumber` + phone), material checks | Owner, Admin, Manager, Customer (own) |
| **Production** | `/api/v1/production` | Work orders, 8-stage progress, employee task updates, S3/Cloudinary media uploads, QC inspections | Supervisor, Employee (assigned), Manager, Admin, Customer (approved media) |
| **Invoices** | `/api/v1/invoices` | GST invoice generation, adjustments, PDF downloads, ledger balances | Accountant, Owner, Admin, Customer (own) |
| **Payments** | `/api/v1/payments` | Razorpay order creation, signed webhook verification, cash receipt recording & confirmation | Accountant, Owner, Customer (own), Public webhook (HMAC verified) |
| **Deliveries** | `/api/v1/deliveries` | Distance calculation, vehicle assignment, dispatch, status progression, proof of delivery | Admin, Supervisor, Delivery Staff, Customer (own) |
| **Notifications** | `/api/v1/notifications` | Unread counts, notification feed, mark-read, FCM token registration | All authenticated users |
| **Reports** | `/api/v1/reports` | DB-backed dashboard KPIs, monthly revenue/order charts, inventory/GST CSV & PDF exports | Owner, Admin, Accountant, Manager, Storekeeper |
| **Audit** | `/api/v1/audit` | Searchable security & business action audit trail | Owner, Admin |

---

## Real-Time WebSocket Channels (`/ws`)

| Topic / Queue | Payload | Subscribers |
|---|---|---|
| `/topic/admin/dashboard` | Order confirmations, quotation submissions, low-stock alerts | Owner, Admin, Manager |
| `/topic/production/{orderId}` | Stage transitions, QC updates, approved media events | Customer (owner), Supervisor, Admin |
| `/user/queue/notifications` | Targeted user alerts (approvals, payments, task assignments, dispatch) | Authenticated User |

---

## Phase 1 Implemented Endpoints

- `GET /api/v1/system/health` — Live service health, database connectivity probe, active profile, Flyway schema status.
- `GET /api/v1/system/public-info` — Official company metadata (`Sree Selvan Industries`, address, tagline, non-sensitive public platform capabilities).
- `GET /swagger-ui.html` / `GET /v3/api-docs` — Interactive OpenAPI documentation.
