import { useEffect } from "react";
import { Route, Routes, useLocation } from "react-router-dom";
import { PortalLayout } from "@/layouts/PortalLayout";
import { PublicLayout } from "@/layouts/PublicLayout";
import { AboutPage } from "@/pages/AboutPage";
import { AdminDashboardPage } from "@/pages/AdminDashboardPage";
import { AdminLoginGatePage } from "@/pages/AdminLoginGatePage";
import { AiEnquiriesAdminPage } from "@/pages/AiEnquiriesAdminPage";
import { AiQuotationEnquiryPage } from "@/pages/AiQuotationEnquiryPage";
import { AuthFlowPage } from "@/pages/AuthFlowPage";
import { CustomerPortalAuthPage } from "@/pages/CustomerPortalAuthPage";
import { CustomerProfilePage } from "@/pages/CustomerProfilePage";
import { CustomersCrmPage } from "@/pages/CustomersCrmPage";
import { EmployeesAdminPage } from "@/pages/EmployeesAdminPage";
import { HomePage } from "@/pages/HomePage";
import {
  DeliveriesAdminPage,
  InvoicesAdminPage,
  PaymentsAdminPage,
} from "@/pages/BillingDeliveriesAdminPage";
import {
  CustomerDashboardPage,
  CustomerDeliveriesPage,
  CustomerInvoicesPage,
  CustomerOrdersPage,
  CustomerPaymentsPage,
  CustomerProductionPage,
  CustomerQuotationsPage,
} from "@/pages/CustomerPortalPages";
import { MaterialsInventoryPage } from "@/pages/MaterialsInventoryPage";
import { OrdersAdminPage, ProductionAdminPage } from "@/pages/OrdersProductionAdminPage";
import { PricingAdminPage } from "@/pages/PricingAdminPage";
import { ProductCatalogPage } from "@/pages/ProductCatalogPage";
import { ProductsAdminPage } from "@/pages/ProductsAdminPage";
import { ProjectsWorkspacePage } from "@/pages/ProjectsWorkspacePage";
import { PublicProjectsPage } from "@/pages/PublicProjectsPage";
import { PublicSectionPage } from "@/pages/PublicSectionPage";
import { PurchasesPage } from "@/pages/PurchasesPage";
import { QuotationsAdminPage } from "@/pages/QuotationsAdminPage";
import {
  NotificationsCenterPage,
  ReportsAdminPage,
  SystemSettingsAdminPage,
} from "@/pages/ReportsNotificationsSettingsPage";
import { ServicesPage } from "@/pages/ServicesPage";
import { SuppliersPage } from "@/pages/SuppliersPage";
import { useAuth } from "@/contexts/AuthContext";
import {
  ADMIN_NAV_ITEMS,
  CUSTOMER_NAV_ITEMS,
} from "@/routes/navigation";

const ADMIN_PORTAL_PATHS = new Set(ADMIN_NAV_ITEMS.map((item) => item.to));

function AdminRouteSessionWatcher() {
  const location = useLocation();
  const { isAdminAuthenticated, lockAdminGate } = useAuth();

  useEffect(() => {
    if (isAdminAuthenticated && !ADMIN_PORTAL_PATHS.has(location.pathname)) {
      lockAdminGate();
    }
  }, [isAdminAuthenticated, location.pathname, lockAdminGate]);

  return null;
}

function AdminProtectedPortalLayout() {
  const { isAdminAuthenticated } = useAuth();
  if (!isAdminAuthenticated) {
    return <AdminLoginGatePage />;
  }
  return (
    <PortalLayout
      portalTitle="Sree Selvan Industries Dashboard"
      portalSubtitle="Admin & Operations"
      navItems={ADMIN_NAV_ITEMS}
      roleLabel="Admin Preview"
    />
  );
}

export function AppRouter() {
  return (
    <>
      <AdminRouteSessionWatcher />
      <Routes>
      {/* Public Company Website */}
      <Route element={<PublicLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/about" element={<AboutPage />} />
        <Route path="/products" element={<ProductCatalogPage />} />
        <Route path="/products/:id" element={<ProductCatalogPage />} />
        <Route path="/services" element={<ServicesPage />} />
        <Route
          path="/gallery"
          element={
            <PublicSectionPage
              title="Product Gallery"
              description="Verified fabrication photography managed via cloud media storage."
              phase="Phase 3"
            />
          }
        />
        <Route path="/projects" element={<PublicProjectsPage />} />
        <Route path="/enquiry" element={<AiQuotationEnquiryPage mode="enquiry" />} />
        <Route path="/ai-quotation" element={<AiQuotationEnquiryPage mode="ai" />} />
        <Route
          path="/contact"
          element={
            <PublicSectionPage
              title="Contact Sree Selvan Industries"
              description="Visit us at 324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India."
              phase="Phase 1–2"
            />
          }
        />
        <Route path="/login" element={<AuthFlowPage mode="login" />} />
        <Route path="/register" element={<AuthFlowPage mode="register" />} />
        <Route path="/portal" element={<CustomerPortalAuthPage />} />
      </Route>

      {/* Admin & Operations Dashboard */}
      <Route element={<AdminProtectedPortalLayout />}>
        <Route path="/dashboard" element={<AdminDashboardPage />} />
        <Route path="/customers" element={<CustomersCrmPage />} />
        <Route path="/projects-admin" element={<ProjectsWorkspacePage />} />
        <Route path="/products-admin" element={<ProductsAdminPage />} />
        <Route path="/materials" element={<MaterialsInventoryPage />} />
        <Route path="/inventory" element={<MaterialsInventoryPage />} />
        <Route path="/suppliers" element={<SuppliersPage />} />
        <Route path="/purchases" element={<PurchasesPage />} />
        <Route path="/pricing" element={<PricingAdminPage />} />
        <Route path="/ai-enquiries" element={<AiEnquiriesAdminPage />} />
        <Route path="/quotations" element={<QuotationsAdminPage />} />
        <Route path="/orders" element={<OrdersAdminPage />} />
        <Route path="/production" element={<ProductionAdminPage />} />
        <Route path="/employees" element={<EmployeesAdminPage />} />
        <Route path="/invoices" element={<InvoicesAdminPage />} />
        <Route path="/payments" element={<PaymentsAdminPage />} />
        <Route path="/deliveries" element={<DeliveriesAdminPage />} />
        <Route path="/reports" element={<ReportsAdminPage />} />
        <Route path="/notifications" element={<NotificationsCenterPage />} />
        <Route path="/settings" element={<SystemSettingsAdminPage />} />
      </Route>

      {/* Customer Portal */}
      <Route
        element={
          <PortalLayout
            portalTitle="Customer Portal"
            portalSubtitle="Sree Selvan Industries"
            navItems={CUSTOMER_NAV_ITEMS}
            roleLabel="Customer Portal"
          />
        }
      >
        <Route path="/customer/dashboard" element={<CustomerDashboardPage />} />
        <Route path="/customer/profile" element={<CustomerProfilePage />} />
        <Route path="/customer/projects" element={<ProjectsWorkspacePage isCustomerPortal />} />
        <Route path="/customer/products" element={<ProductCatalogPage />} />
        <Route path="/customer/enquiry" element={<AiQuotationEnquiryPage mode="enquiry" />} />
        <Route path="/customer/ai-quotation" element={<AiQuotationEnquiryPage mode="ai" />} />
        <Route path="/customer/quotations" element={<CustomerQuotationsPage />} />
        <Route path="/customer/orders" element={<CustomerOrdersPage />} />
        <Route path="/customer/production" element={<CustomerProductionPage />} />
        <Route path="/customer/invoices" element={<CustomerInvoicesPage />} />
        <Route path="/customer/payments" element={<CustomerPaymentsPage />} />
        <Route path="/customer/deliveries" element={<CustomerDeliveriesPage />} />
        <Route path="/customer/notifications" element={<NotificationsCenterPage />} />
        <Route path="/customer/*" element={<CustomerDashboardPage />} />
      </Route>

      <Route
        path="*"
        element={
          <PublicLayout />
        }
      />
    </Routes>
    </>
  );
}
