# Sree Selvan Industries — Complete PostgreSQL Schema Reference

**Database Engine:** PostgreSQL 18  
**Migration Tool:** Flyway (`backend/src/main/resources/db/migration/`)  
**Primary Key Strategy:** UUID (`gen_random_uuid()`)  
**Timestamps:** `TIMESTAMPTZ` (UTC)  
**Monetary / Measurement Precision:** `NUMERIC(14,2)` for INR amounts, `NUMERIC(12,4)` for dimensions/weights/quantities.

---

## Domain Summary (62 Core Tables)

### 1. Identity & Access (`V1__init_identity_and_access.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `users` | Login accounts across internal staff & customers | Unique `email`, `phone`, BCrypt password hash, status enum |
| `refresh_tokens` | Rotatable & revocable JWT refresh tokens | FK `user_id` -> `users`, unique `token_hash`, `expires_at` |
| `roles` | System roles (`OWNER`, `ADMIN`, `MANAGER`, `ACCOUNTANT`, `STOREKEEPER`, `PRODUCTION_SUPERVISOR`, `EMPLOYEE`, `CUSTOMER`) | Unique `code` |
| `permissions` | Fine-grained permission codes (`QUOTATION_APPROVE`, `PRICING_EDIT`, etc.) | Unique `code` |
| `user_roles` | Many-to-many user-to-role mapping | FK `user_id` -> `users`, `role_id` -> `roles`, composite PK |
| `role_permissions` | Many-to-many role-to-permission mapping | FK `role_id` -> `roles`, `permission_id` -> `permissions`, composite PK |
| `customers` | B2C (`INDIVIDUAL`) and B2B (`BUSINESS`) customer profiles, including guest enquiries | Optional FK `user_id` -> `users`, unique `customer_code`, `gst_number`, guest linking status |
| `employees` | Internal staff metadata, designations, skills, hourly/daily wage config | FK `user_id` -> `users`, unique `employee_code` |
| `customer_addresses` | Multiple shipping/site/billing addresses per customer | FK `customer_id` -> `customers`, lat/lng coordinates for routing |
| `customer_projects` | Multi-project support for contractors, engineers, and builders | FK `customer_id` -> `customers`, optional `site_address_id` -> `customer_addresses` |

### 2. Products & Catalog (`V2__products_and_fabrication_templates.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `product_categories` | Configurable product categories (Gates, Windows, Grills, Railings, Frames, Custom) | Unique `slug`, `is_active`, self-referencing `parent_id` |
| `products` | Fabrication products supporting `AREA_BASED` or `MATERIAL_BASED` pricing | FK `category_id` -> `product_categories`, unique `sku` |
| `product_images` | Cloud URLs and primary display ordering for product galleries | FK `product_id` -> `products` |
| `product_specifications` | Structured technical specs (steel gauge, finish options, dimensions) | FK `product_id` -> `products` |
| `fabrication_templates` | Approved fabrication recipes defining default labour & calculation parameters | FK `product_id` -> `products` |

### 3. Materials, Inventory & Stock Ledger (`V3__materials_and_inventory.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `material_categories` | Raw material groups (MS Square Pipe, MS Rectangular Pipe, Sheet, Paint, etc.) | Unique `code` |
| `materials` | Master raw material definitions, UOM, minimum reorder threshold | FK `category_id` -> `material_categories`, unique `material_code` |
| `material_rates` | Active & historical per-kg / per-piece / per-metre / per-sqft rates | FK `material_id` -> `materials`, `effective_from`, `effective_to`, `updated_by` |
| `material_bom` | Bill of materials linking fabrication templates to required raw materials & wastage % | FK `template_id` -> `fabrication_templates`, `material_id` -> `materials` |
| `inventory` | Real-time stock state per material (`available_stock`, `reserved_stock`, `consumed_stock`) | Unique FK `material_id` -> `materials`, non-negative `CHECK` constraints, `version` optimistic lock |
| `stock_transactions` | Immutable append-only ledger of every stock movement | FK `material_id` -> `materials`, `created_by` -> `users`, signed quantity + balance snapshots |
| `material_allocations` | Stock reserved against specific confirmed orders | FK `order_id` -> `orders`, `material_id` -> `materials` (added after `orders` table or FK constraint added in `V6`) |
| `material_consumption` | Actual raw material consumed during workshop execution | FK `order_id` -> `orders`, `material_id` -> `materials`, `recorded_by` -> `users` |

### 4. Suppliers & Purchasing (`V4__suppliers_and_purchases.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `suppliers` | Steel & consumable vendor profiles, GSTIN, credit terms, outstanding balance | Unique `supplier_code` |
| `purchase_orders` | Purchase orders issued to replenish low-stock materials | FK `supplier_id` -> `suppliers`, unique `po_number` |
| `purchase_order_items` | Line items for each PO | FK `purchase_order_id` -> `purchase_orders`, `material_id` -> `materials` |
| `goods_receipts` | Material receiving notes & supplier invoice verification triggering stock increase | FK `purchase_order_id` -> `purchase_orders`, `received_by` -> `users` |
| `supplier_payments` | Outbound payments against supplier invoices | FK `supplier_id` -> `suppliers`, `purchase_order_id` -> `purchase_orders` |

### 5. Pricing Engine Configuration (`V5__pricing_configuration.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `pricing_rules` | Configurable calculation rules, wastage percentages, GST slabs, customer-specific overrides | Optional FK `product_category_id`, optional FK `customer_id` |
| `labour_rates` | Fabrication, welding, cutting, installation, finishing labour rates | Unique `rate_code`, effective dates |
| `finishing_rates` | Painting, powder coating, galvanizing, polishing rates per unit/sqft | Unique `rate_code`, effective dates |
| `transport_rates` | Vehicle-specific base fee, rate per kg per km, min charge, loading/unloading, return-trip multiplier | Links to `vehicles` or vehicle type |
| `pricing_history` | Immutable audit log of every rate change across material/labour/finishing/transport/rules | `entity_type`, `entity_id`, `old_value` JSONB, `new_value` JSONB, `changed_by` -> `users` |

### 6. AI Enquiries & Quotations (`V6__ai_enquiries_and_quotations.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `ai_enquiries` | Customer natural-language / structured fabrication enquiry sessions | FK `customer_id`, optional `project_id`, `delivery_address_id`, extracted JSON specs |
| `ai_enquiry_messages` | Turn-by-turn customer & AI assistant transcript | FK `enquiry_id` -> `ai_enquiries` |
| `quotations` | Formal quotation headers with immutable totals, rate snapshot, validity & approval state | Unique `quotation_number`, FK `customer_id`, optional `enquiry_id`, `project_id` |
| `quotation_items` | Line items storing width, height, area, quantity, pricing mode, material/labour breakdown | FK `quotation_id` -> `quotations`, optional `product_id`, `template_id` |
| `quotation_versions` | Full JSONB historical snapshots on every revision | FK `quotation_id` -> `quotations`, unique `(quotation_id, version_number)` |
| `quotation_approvals` | Mandatory manager review decision log (`APPROVED`, `REVISION_REQUIRED`, `REJECTED`) | FK `quotation_id` -> `quotations`, `reviewed_by` -> `users` |

### 7. Orders & Production Tracking (`V7__orders_and_production.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `orders` | Confirmed customer orders converted 1-to-1 from accepted approved quotations | Unique `order_number`, unique FK `quotation_id`, FK `customer_id`, `accepted_snapshot` JSONB |
| `order_items` | Locked line items copied from accepted quotation | FK `order_id` -> `orders` |
| `work_orders` | Workshop execution jobs tracking the 8 production stages | Unique `work_order_number`, FK `order_id` -> `orders`, `supervisor_id` -> `employees` |
| `production_tasks` | Stage-level tasks (Material Prep, Cutting, Welding, Finishing, QC) | FK `work_order_id` -> `work_orders` |
| `employee_assignments` | Staff assigned to specific production tasks | FK `task_id` -> `production_tasks`, `employee_id` -> `employees` |
| `work_updates` | Progress notes and stage transition logs | FK `work_order_id`, optional `task_id`, `updated_by` -> `users` |
| `work_media` | Photos/videos stored in S3/Cloudinary with `customer_visible` approval flag | FK `work_order_id`, optional `work_update_id`, `uploaded_by` -> `users` |
| `quality_inspections` | Supervisor QC sign-off checklists & pass/rework verdict | FK `work_order_id`, `inspector_id` -> `employees` |

### 8. Billing, Invoices & Payments (`V8__invoices_and_payments.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `invoices` | Tax invoices referencing order, GST breakdown, advance, paid & balance amounts | Unique `invoice_number`, FK `order_id`, `customer_id` |
| `invoice_items` | Itemized cost rows (material, labour, finishing, transport, other, HSN/SAC, GST %) | FK `invoice_id` -> `invoices` |
| `payments` | Confirmed & pending customer payments (Razorpay / UPI / Cash / Adjustment) | Unique `payment_reference`, FK `invoice_id`, `order_id`, `customer_id` |
| `payment_transactions` | Idempotent Razorpay order/payment/webhook audit log with signature verification flag | FK `payment_id`, unique `idempotency_key`, `gateway_event_id` |
| `cash_receipts` | Receipt metadata for cash collections verified by accountant/admin | Unique `receipt_number`, FK `payment_id`, `collected_by`, `confirmed_by` |
| `refunds` | Gateway or manual refunds linked to original payment | FK `payment_id`, unique `refund_reference` |

### 9. Fleet & Delivery Management (`V9__deliveries_and_logistics.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `vehicles` | Company/contract transport vehicles with payload capacity (kg) & type | Unique `registration_number` |
| `delivery_routes` | Stored dispatch-to-delivery road distance calculations from routing API | Origin/destination addresses, distance km, method, route metadata JSONB |
| `deliveries` | Order dispatch records, actual dispatch weight, confirmed transport cost, driver | Unique `delivery_number`, FK `order_id`, `customer_address_id`, `vehicle_id`, `route_id` |
| `delivery_status_history` | Append-only timeline of delivery statuses | FK `delivery_id`, `changed_by` -> `users` |
| `delivery_confirmations` | Proof of delivery (recipient name, phone, OTP/signature/photo URL, timestamp) | Unique FK `delivery_id` |

### 10. Notifications, Settings & Audit (`V10__notifications_audit_and_seed.sql`)
| Table | Purpose | Key Constraints & Relations |
|---|---|---|
| `notifications` | In-app & push notification records with read state and deep link target | FK `user_id` -> `users` |
| `notification_preferences` | Per-user WebSocket/FCM/email channel preferences | Unique FK `user_id` -> `users` |
| `audit_logs` | Security & compliance audit log for critical actions across all modules | Optional `actor_user_id`, `entity_type`, `entity_id`, `before_state`, `after_state` |
| `system_settings` | Editable company branding, dispatch address, GST defaults, sample-data toggles | Unique `setting_key` |
