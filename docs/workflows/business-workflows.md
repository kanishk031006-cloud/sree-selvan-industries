# Sree Selvan Industries — Business Workflows

This document captures the operational workflows enforced by the backend state machines and database transactions.

## 1. End-to-End Business Lifecycle

```mermaid
flowchart LR
    A[Customer Enquiry / AI Chat] --> B[Customer & Project Record]
    B --> C[Specification Validation]
    C --> D[Deterministic Pricing Engine\nMaterial/Area + Labour + Transport + GST]
    D --> E[Draft Quotation + Rate Snapshot]
    E --> F{Manager Review}
    F -->|Revise| D
    F -->|Approve| G[Customer Notified + PDF]
    G --> H{Customer Decision}
    H -->|Reject / Request Change| D
    H -->|Accept| I[Unique Order Created]
    I --> J{Material Stock Check}
    J -->|Shortage| K[Purchase Order & Goods Receipt]
    K --> L[Reserve Materials]
    J -->|Sufficient| L
    L --> M[Work Order & Employee Assignment]
    M --> N[Cutting -> Welding -> Finishing -> QC]
    N --> O[Ready for Delivery + Final Dispatch Weight]
    O --> P[Final Transport Calc & Invoice PDF]
    P --> Q[Advance / Partial / Final Payment\nRazorpay Verified or Cash Receipt]
    Q --> R[Dispatched -> Out for Delivery -> Delivered]
    R --> S[Order Completed & Analytics Updated]
```

## 2. Quotation Approval & Order Conversion State Machine

```mermaid
stateDiagram-v2
    [*] --> DRAFT: AI / Manual Draft Created
    DRAFT --> PENDING_MANAGER_APPROVAL: Submitted for Review
    PENDING_MANAGER_APPROVAL --> REVISION_REQUIRED: Manager Requests Edit
    REVISION_REQUIRED --> PENDING_MANAGER_APPROVAL: Revised Version Created
    PENDING_MANAGER_APPROVAL --> APPROVED: Manager Approves (Snapshot Locked)
    PENDING_MANAGER_APPROVAL --> REJECTED_INTERNAL: Manager Rejects
    APPROVED --> CUSTOMER_CHANGE_REQUESTED: Customer Requests Changes
    CUSTOMER_CHANGE_REQUESTED --> DRAFT: New Quotation Version
    APPROVED --> REJECTED_BY_CUSTOMER: Customer Declines
    APPROVED --> EXPIRED: Valid-Until Date Passed
    APPROVED --> ACCEPTED: Customer Accepts -> Creates Order Atomically
```

## 3. Production & Delivery Progression

```mermaid
stateDiagram-v2
    [*] --> ORDER_CONFIRMED
    ORDER_CONFIRMED --> MATERIAL_PREPARATION: Materials Allocated
    MATERIAL_PREPARATION --> CUTTING
    CUTTING --> WELDING
    WELDING --> FINISHING
    FINISHING --> QUALITY_CHECKING: Supervisor Inspection
    QUALITY_CHECKING --> FINISHING: Rework Required
    QUALITY_CHECKING --> PRODUCTION_COMPLETED: QC Passed
    PRODUCTION_COMPLETED --> READY_FOR_DELIVERY
    READY_FOR_DELIVERY --> PENDING_DISPATCH: Delivery Record Created
    PENDING_DISPATCH --> READY_FOR_DISPATCH: Vehicle & Driver Assigned
    READY_FOR_DISPATCH --> DISPATCHED
    DISPATCHED --> OUT_FOR_DELIVERY
    OUT_FOR_DELIVERY --> DELIVERY_EXCEPTION: Issue Logged
    DELIVERY_EXCEPTION --> OUT_FOR_DELIVERY: Re-attempt
    OUT_FOR_DELIVERY --> DELIVERED: POD Confirmed
```

## 4. Inventory Transaction Integrity Rule

Every stock change writes a row to `stock_transactions` inside the same database transaction as the `inventory` update:

- **Goods Receipt (Purchase):** `available_stock += qty` (`RECEIPT`)
- **Order Allocation:** `available_stock -= qty`, `reserved_stock += qty` (`RESERVE`)
- **Production Issue / Consumption:** `reserved_stock -= qty`, `consumed_stock += qty` (`CONSUME`)
- **Order Cancellation Release:** `reserved_stock -= qty`, `available_stock += qty` (`RELEASE`)
- **Authorized Audit Adjustment:** `available_stock += delta` (`ADJUSTMENT`)

Negative stock balances are blocked at both service validation and PostgreSQL `CHECK` constraints (`available_stock >= 0`, `reserved_stock >= 0`, `consumed_stock >= 0`).
