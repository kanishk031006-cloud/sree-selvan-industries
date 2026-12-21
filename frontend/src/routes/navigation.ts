import type { LucideIcon } from "lucide-react";
import {
  BarChart3,
  Bell,
  Bot,
  Boxes,
  Building2,
  ClipboardCheck,
  CreditCard,
  Factory,
  FileSpreadsheet,
  FileText,
  FolderKanban,
  Hammer,
  IndianRupee,
  LayoutDashboard,
  Package,
  Settings,
  ShoppingCart,
  Truck,
  UserCog,
  Users,
  Warehouse,
} from "lucide-react";

export interface NavItem {
  label: string;
  to: string;
  icon: LucideIcon;
  phase: string;
}

export const PUBLIC_NAV_LINKS = [
  { label: "Home", to: "/" },
  { label: "Products", to: "/products" },
  { label: "Services", to: "/services" },
  { label: "Projects", to: "/projects" },
  { label: "AI Quotation", to: "/ai-quotation" },
  { label: "Enquiry", to: "/enquiry" },
  { label: "About", to: "/about" },
  { label: "Contact", to: "/contact" },
];

export const ADMIN_NAV_ITEMS: NavItem[] = [
  { label: "Dashboard", to: "/dashboard", icon: LayoutDashboard, phase: "Phase 1" },
  { label: "Customers", to: "/customers", icon: Users, phase: "Phase 2" },
  { label: "Projects", to: "/projects-admin", icon: FolderKanban, phase: "Phase 2" },
  { label: "Products", to: "/products-admin", icon: Package, phase: "Phase 3" },
  { label: "Materials", to: "/materials", icon: Boxes, phase: "Phase 3" },
  { label: "Inventory", to: "/inventory", icon: Warehouse, phase: "Phase 3" },
  { label: "Suppliers", to: "/suppliers", icon: Building2, phase: "Phase 3" },
  { label: "Purchases", to: "/purchases", icon: ShoppingCart, phase: "Phase 3" },
  { label: "Pricing", to: "/pricing", icon: IndianRupee, phase: "Phase 4" },
  { label: "AI Enquiries", to: "/ai-enquiries", icon: Bot, phase: "Phase 4" },
  { label: "Quotations", to: "/quotations", icon: FileText, phase: "Phase 4" },
  { label: "Orders", to: "/orders", icon: ClipboardCheck, phase: "Phase 5" },
  { label: "Production", to: "/production", icon: Factory, phase: "Phase 5" },
  { label: "Employees", to: "/employees", icon: UserCog, phase: "Phase 2" },
  { label: "Invoices", to: "/invoices", icon: FileSpreadsheet, phase: "Phase 6" },
  { label: "Payments", to: "/payments", icon: CreditCard, phase: "Phase 6" },
  { label: "Deliveries", to: "/deliveries", icon: Truck, phase: "Phase 7" },
  { label: "Reports", to: "/reports", icon: BarChart3, phase: "Phase 8" },
  { label: "Notifications", to: "/notifications", icon: Bell, phase: "Phase 8" },
  { label: "Settings", to: "/settings", icon: Settings, phase: "Phase 1" },
];

export const CUSTOMER_NAV_ITEMS: NavItem[] = [
  { label: "Dashboard", to: "/customer/dashboard", icon: LayoutDashboard, phase: "Phase 1" },
  { label: "Profile", to: "/customer/profile", icon: Users, phase: "Phase 2" },
  { label: "My Projects", to: "/customer/projects", icon: FolderKanban, phase: "Phase 2" },
  { label: "Products", to: "/customer/products", icon: Package, phase: "Phase 3" },
  { label: "New Enquiry", to: "/customer/enquiry", icon: Hammer, phase: "Phase 2" },
  { label: "AI Assistant", to: "/customer/ai-quotation", icon: Bot, phase: "Phase 4" },
  { label: "Quotations", to: "/customer/quotations", icon: FileText, phase: "Phase 4" },
  { label: "Orders", to: "/customer/orders", icon: ClipboardCheck, phase: "Phase 5" },
  { label: "Production", to: "/customer/production", icon: Factory, phase: "Phase 5" },
  { label: "Invoices", to: "/customer/invoices", icon: FileSpreadsheet, phase: "Phase 6" },
  { label: "Payments", to: "/customer/payments", icon: CreditCard, phase: "Phase 6" },
  { label: "Deliveries", to: "/customer/deliveries", icon: Truck, phase: "Phase 7" },
  { label: "Notifications", to: "/customer/notifications", icon: Bell, phase: "Phase 8" },
];
