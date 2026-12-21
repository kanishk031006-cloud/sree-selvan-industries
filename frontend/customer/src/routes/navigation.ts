import {
  Bell,
  Bot,
  ClipboardCheck,
  CreditCard,
  Factory,
  FileSpreadsheet,
  FileText,
  FolderKanban,
  Hammer,
  LayoutDashboard,
  Package,
  Truck,
  Users,
} from "lucide-react";
import type { NavItem } from "@shared/types/navigation";

export type { NavItem };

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

export const CUSTOMER_NAV_ITEMS: NavItem[] = [
  { label: "Dashboard", to: "/customer/dashboard", icon: LayoutDashboard },
  { label: "Profile", to: "/customer/profile", icon: Users },
  { label: "My Projects", to: "/customer/projects", icon: FolderKanban },
  { label: "Products", to: "/customer/products", icon: Package },
  { label: "New Enquiry", to: "/customer/enquiry", icon: Hammer },
  { label: "AI Assistant", to: "/customer/ai-quotation", icon: Bot },
  { label: "Quotations", to: "/customer/quotations", icon: FileText },
  { label: "Orders", to: "/customer/orders", icon: ClipboardCheck },
  { label: "Production", to: "/customer/production", icon: Factory },
  { label: "Invoices", to: "/customer/invoices", icon: FileSpreadsheet },
  { label: "Payments", to: "/customer/payments", icon: CreditCard },
  { label: "Deliveries", to: "/customer/deliveries", icon: Truck },
  { label: "Notifications", to: "/customer/notifications", icon: Bell },
];
