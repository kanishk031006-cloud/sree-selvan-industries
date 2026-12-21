# Sree Selvan Industries — Database Design Guide

## Core Design Principles

1. **No Oversized Denormalized Tables:** Every entity is normalized across 62 focused relational tables with explicit foreign keys, check constraints, and purpose-built indexes.
2. **Financial & Measurement Precision:**
   - All monetary values (`unit_rate`, `subtotal`, `tax_amount`, `total_amount`, `outstanding_balance`) use `NUMERIC(14, 2)`.
   - All dimensions, areas, weights, and stock quantities use `NUMERIC(12, 4)` to prevent truncation errors during unit conversions (feet, inches, metres, kg).
3. **Immutable Audit & Snapshots:**
   - `pricing_history` records every rate modification with actor ID and timestamp.
   - `quotation_versions` preserves JSONB snapshots so price edits never alter existing quotations.
   - `orders.accepted_quotation_snapshot` freezes the exact accepted terms at order creation.
   - `stock_transactions` records every single increase, reservation, consumption, release, and adjustment.
   - `payment_transactions` records every gateway callback/webhook with idempotency keys.
4. **Concurrency Control:**
   - `inventory` includes both `version BIGINT` (optimistic locking) and non-negative `CHECK` constraints (`available_stock >= 0`, `reserved_stock >= 0`, `consumed_stock >= 0`) paired with pessimistic row locking (`SELECT ... FOR UPDATE`) in order reservation services.
5. **Soft Deactivation over Hard Deletion:**
   - Reference and operational entities (`users`, `customers`, `employees`, `products`, `materials`, `suppliers`, `vehicles`) expose `is_active` / `deleted_at` columns so historical invoices, quotations, and stock trails retain referential integrity.
6. **UTC Timestamps:**
   - Every table includes `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()` and `updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`.

## Indexing Strategy

- Foreign keys on child tables (`customer_id`, `project_id`, `quotation_id`, `order_id`, `work_order_id`, `invoice_id`, `material_id`) have explicit B-tree indexes for fast portal filtering and reporting joins.
- Unread notification inbox queries use partial composite index `idx_notifications_user_unread ON notifications (user_id, created_at DESC) WHERE is_read = FALSE`.
- Low-stock detection queries index `inventory` & `materials` thresholds.
- Active master rates use partial/effective-date indexes (`WHERE is_active = TRUE`).

## Migration Ordering Strategy

1. `V1`: Core identity, RBAC (`users`, `roles`, `permissions`), customers, employees, addresses, projects.
2. `V2`: Product categories, products, images, specifications, fabrication templates.
3. `V3`: Material categories, materials, rates, BOM, inventory ledger (`inventory`, `stock_transactions`).
4. `V4`: Suppliers, purchase orders, PO items, goods receipts, supplier payments.
5. `V5`: Pricing rules, labour rates, finishing rates, transport rates, pricing history.
6. `V6`: AI enquiries, AI conversation messages, quotations, items, versions, approvals.
7. `V7`: Orders, order items, material allocations/consumption, work orders, tasks, assignments, updates, media, QC inspections.
8. `V8`: Invoices, invoice items, payments, payment transactions, cash receipts, refunds.
9. `V9`: Vehicles, delivery routes, deliveries, status history, delivery confirmations.
10. `V10`: Notifications, notification preferences, audit logs, system settings, and initial RBAC + configurable sample development seed data.
