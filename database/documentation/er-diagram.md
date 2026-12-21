# Sree Selvan Industries — Database Entity-Relationship (ER) Diagram

All 62 normalized relational tables are organized by domain and versioned through Flyway migrations (`V1` through `V10`).

---

## 1. Identity, Access, Customers, Projects & Employees

```mermaid
erDiagram
    users ||--o{ user_roles : has
    users ||--o{ refresh_tokens : issues
    roles ||--o{ user_roles : assigned_to
    roles ||--o{ role_permissions : grants
    permissions ||--o{ role_permissions : mapped_in
    users ||--o| customers : links_to
    users ||--o| employees : links_to
    customers ||--o{ customer_projects : owns
    customers ||--o{ customer_addresses : has
    customer_projects ||--o| customer_addresses : site_address
```

## 2. Products, Materials, Inventory, Suppliers & Purchases

```mermaid
erDiagram
    product_categories ||--o{ products : contains
    products ||--o{ product_images : has
    products ||--o{ product_specifications : defines
    products ||--o{ fabrication_templates : uses
    fabrication_templates ||--o{ material_bom : specifies
    material_categories ||--o{ materials : groups
    materials ||--o{ material_bom : consumed_in
    materials ||--o{ material_rates : priced_by
    materials ||--|| inventory : tracked_in
    inventory ||--o{ stock_transactions : logs
    suppliers ||--o{ purchase_orders : receives
    purchase_orders ||--o{ purchase_order_items : contains
    materials ||--o{ purchase_order_items : ordered_as
    purchase_orders ||--o{ goods_receipts : fulfilled_by
    suppliers ||--o{ supplier_payments : paid_via
```

## 3. Pricing, AI Enquiries, Quotations, Orders & Production

```mermaid
erDiagram
    customers ||--o{ ai_enquiries : initiates
    customer_projects ||--o{ ai_enquiries : scoped_to
    ai_enquiries ||--o{ ai_enquiry_messages : contains
    ai_enquiries ||--o{ quotations : generates
    customers ||--o{ quotations : receives
    customer_projects ||--o{ quotations : belongs_to
    quotations ||--o{ quotation_items : itemizes
    quotations ||--o{ quotation_versions : snapshots
    quotations ||--o{ quotation_approvals : reviewed_in
    quotations ||--o| orders : converts_to
    customers ||--o{ orders : places
    orders ||--o{ order_items : contains
    orders ||--o{ material_allocations : reserves
    orders ||--o{ material_consumption : consumes
    orders ||--o{ work_orders : schedules
    work_orders ||--o{ production_tasks : breaks_into
    production_tasks ||--o{ employee_assignments : assigned_to
    employees ||--o{ employee_assignments : executes
    work_orders ||--o{ work_updates : records
    work_updates ||--o{ work_media : attaches
    work_orders ||--o{ quality_inspections : verified_by
```

## 4. Finance, Billing, Deliveries, Notifications & Audit

```mermaid
erDiagram
    orders ||--o{ invoices : billed_by
    customers ||--o{ invoices : billed_to
    invoices ||--o{ invoice_items : details
    invoices ||--o{ payments : settled_by
    payments ||--o{ payment_transactions : gateway_events
    payments ||--o| cash_receipts : cash_proof
    payments ||--o{ refunds : refunded_via
    orders ||--o{ deliveries : shipped_via
    vehicles ||--o{ deliveries : carries
    delivery_routes ||--o{ deliveries : routed_by
    deliveries ||--o{ delivery_status_history : tracks
    deliveries ||--o| delivery_confirmations : confirmed_by
    users ||--o{ notifications : receives
    users ||--o{ notification_preferences : configures
    users ||--o{ audit_logs : performs
```

## 5. Pricing Configuration Relationships

```mermaid
erDiagram
    pricing_rules ||--o{ pricing_history : audited_by
    labour_rates ||--o{ pricing_history : audited_by
    finishing_rates ||--o{ pricing_history : audited_by
    transport_rates ||--o{ pricing_history : audited_by
    material_rates ||--o{ pricing_history : audited_by
    quotations }o--o| transport_rates : estimates_with
    deliveries }o--o| transport_rates : settles_with
```
