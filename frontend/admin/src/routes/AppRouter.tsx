import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "@shared/contexts/AuthContext";
import { PortalLayout } from "@shared/layouts/PortalLayout";
import { NotificationsCenterPage } from "@shared/pages/NotificationsCenterPage";
import { ProjectsWorkspacePage } from "@shared/pages/ProjectsWorkspacePage";
import { AddOfflineProjectPage } from "@/pages/AddOfflineProjectPage";
import { AdminAuthPage } from "@/pages/AdminAuthPage";
import { AdminDashboardPage } from "@/pages/AdminDashboardPage";
import { AdminLoginGatePage } from "@/pages/AdminLoginGatePage";
import { AiEnquiriesAdminPage } from "@/pages/AiEnquiriesAdminPage";
import {
  DeliveriesAdminPage,
  InvoicesAdminPage,
  PaymentsAdminPage,
} from "@/pages/BillingDeliveriesAdminPage";
import { CustomersCrmPage } from "@/pages/CustomersCrmPage";
import { EmployeesAdminPage } from "@/pages/EmployeesAdminPage";
import { MaterialsInventoryPage } from "@/pages/MaterialsInventoryPage";
import { OrdersAdminPage, ProductionAdminPage } from "@/pages/OrdersProductionAdminPage";
import { PricingAdminPage } from "@/pages/PricingAdminPage";
import { ProductsAdminPage } from "@/pages/ProductsAdminPage";
import { PurchasesPage } from "@/pages/PurchasesPage";
import { QuotationsAdminPage } from "@/pages/QuotationsAdminPage";
import {
  ReportsAdminPage,
  SystemSettingsAdminPage,
} from "@/pages/ReportsNotificationsSettingsPage";
import { SuppliersPage } from "@/pages/SuppliersPage";
import { ADMIN_NAV_ITEMS } from "@/routes/navigation";

const CUSTOMER_APP_URL =
  import.meta.env.VITE_CUSTOMER_APP_URL ?? "http://localhost:5173";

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
      signInPath="/auth"
      signInLabel="Staff Sign In"
      notificationPath="/notifications"
      publicWebsiteHref={CUSTOMER_APP_URL}
      publicWebsiteExternal
      publicWebsiteLabel="Customer Website"
      portalSwitchLinks={[
        { label: "Admin Dashboard", to: "/dashboard" },
      ]}
    />
  );
}

function AdminEntryRoute() {
  const { isAdminAuthenticated } = useAuth();
  if (isAdminAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }
  return <AdminLoginGatePage />;
}

export function AppRouter() {
  return (
    <Routes>
      {/* Entry Point: Admin Login */}
      <Route path="/" element={<AdminEntryRoute />} />

      {/* Admin & Operations Dashboard */}
      <Route element={<AdminProtectedPortalLayout />}>
        <Route path="/dashboard" element={<AdminDashboardPage />} />
        <Route path="/auth" element={<AdminAuthPage />} />
        <Route path="/customers" element={<CustomersCrmPage />} />
        <Route
          path="/projects-admin"
          element={
            <ProjectsWorkspacePage
              addProjectPath="/projects-admin/new"
              allowStatusEdit
            />
          }
        />
        <Route path="/projects-admin/new" element={<AddOfflineProjectPage />} />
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

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
