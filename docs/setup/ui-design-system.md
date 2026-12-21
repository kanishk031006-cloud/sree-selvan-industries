# Sree Selvan Industries — UI Design System

**Visual Identity:** Precision Industrial SaaS — clean engineering clarity pairing graphite & slate structure with high-contrast Industrial Orange action cues and light operational workspaces.

---

## 1. Color Tokens

| Token | Hex | CSS Variable | Usage |
|---|---|---|---|
| **Industrial Orange** | `#F97316` | `--color-brand-primary` | Primary CTAs, active indicators, key industrial highlights |
| **Industrial Orange Hover** | `#EA580C` | `--color-brand-primary-hover` | Button hover states |
| **Graphite Black** | `#171717` | `--color-surface-graphite` | Hero headers, public dark sections, high-emphasis text |
| **Dark Slate** | `#1E293B` | `--color-surface-slate` | Sidebar navigation shell, enterprise table headers |
| **Secondary Slate** | `#475569` | `--color-text-secondary` | Body copy, labels, metadata |
| **Background Canvas** | `#F8FAFC` | `--color-bg-canvas` | Main dashboard & portal page canvas (light surface balance) |
| **Pure White** | `#FFFFFF` | `--color-bg-card` | Cards, forms, modals, top bar |
| **Border / Hairline** | `#E2E8F0` | `--color-border` | Crisp 1px card and table dividers |
| **Success Green** | `#16A34A` | `--color-status-success` | Approved quotations, verified payments, Delivered badges |
| **Warning Amber** | `#F59E0B` | `--color-status-warning` | Pending review, low stock alerts, in-progress stages |
| **Error Red** | `#DC2626` | `--color-status-error` | Overdue balances, rejected quotes, critical shortages |

---

## 2. Typography & Hierarchy

- **Display / Headings:** `Plus Jakarta Sans` / `Inter` (`font-semibold` / `font-bold`, tight tracking `-0.02em`).
- **Body / UI:** `Inter`, system sans fallback (`14px` base in dense dashboards, `16px` on public marketing copy).
- **Monospace / Codes & Amounts:** `JetBrains Mono` / tabular numerals (`tabular-nums`) for Quotation IDs (`SSI-QT-...`), Order IDs (`SSI-ORD-...`), steel weights (`kg`), dimensions (`ft` / `mm`), and INR currency (`₹`).

---

## 3. Core Reusable UI Components (Phase 1 Foundation)

Implemented in `frontend/src/components/`:
- **Primitives (`ui/`):** `Button`, `Badge`, `Card`, `Input`, `Label`, `Textarea`, `Select`, `Dialog`, `DropdownMenu`, `Separator`, `Skeleton`, `Tabs`, `Tooltip`
- **Common (`common/`):** `BrandLogo`, `StatusBadge`, `EmptyState`, `LoadingSpinner`, `PageSkeleton`, `ConfirmDialog`, `SampleDataNotice`
- **Dashboard (`dashboard/`):** `StatCard`, `PageHeader`, `BreadcrumbNav`, `DataTable` (responsive table + mobile card fallback), `ChartContainer` (Recharts wrapper)
- **Layouts (`layouts/`):**
  - `PublicLayout`: Top navigation, mobile drawer, company details footer
  - `PortalLayout`: Collapsible dark-slate sidebar, mobile sheet drawer, top bar with global search, notification centre popover, profile menu, and breadcrumb trail — shared and themed across Admin, Customer, and Employee portals.

---

## 4. Accessibility & Responsiveness Rules

- Minimum `4.5:1` contrast for text on both `#F8FAFC`/`#FFFFFF` and `#1E293B`/`#171717` surfaces.
- Full keyboard focus rings (`focus-visible:ring-2 focus-visible:ring-orange-500`).
- Breakpoints tested across mobile (`375px`), tablet (`768px`), laptop (`1280px`), and desktop (`1440px+`).
- Tables gracefully convert or scroll horizontally inside responsive containers without breaking viewport width.
