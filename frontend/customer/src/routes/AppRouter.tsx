import { Navigate, Route, Routes } from "react-router-dom";
import { PortalLayout } from "@shared/layouts/PortalLayout";
import { NotificationsCenterPage } from "@shared/pages/NotificationsCenterPage";
import { ProjectsWorkspacePage } from "@shared/pages/ProjectsWorkspacePage";
import { PublicLayout } from "@/layouts/PublicLayout";
import { AboutPage } from "@/pages/AboutPage";
import { AiQuotationEnquiryPage } from "@/pages/AiQuotationEnquiryPage";
import { AuthFlowPage } from "@/pages/AuthFlowPage";
import { ContactPage } from "@/pages/ContactPage";
import { CustomerPortalAuthPage } from "@/pages/CustomerPortalAuthPage";
import {
  CustomerDashboardPage,
  CustomerDeliveriesPage,
  CustomerInvoicesPage,
  CustomerOrdersPage,
  CustomerPaymentsPage,
  CustomerProductionPage,
  CustomerQuotationsPage,
} from "@/pages/CustomerPortalPages";
import { CustomerProfilePage } from "@/pages/CustomerProfilePage";
import { GalleryPage } from "@/pages/GalleryPage";
import { HomePage } from "@/pages/HomePage";
import { ProductCatalogPage } from "@/pages/ProductCatalogPage";
import { ProjectRequirementsPage } from "@/pages/ProjectRequirementsPage";
import { PublicProjectsPage } from "@/pages/PublicProjectsPage";
import { ServicesPage } from "@/pages/ServicesPage";
import { CUSTOMER_NAV_ITEMS } from "@/routes/navigation";

export function AppRouter() {
  return (
    <Routes>
      {/* Public Company Website */}
      <Route element={<PublicLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/about" element={<AboutPage />} />
        <Route path="/products" element={<ProductCatalogPage />} />
        <Route path="/products/:id" element={<ProductCatalogPage />} />
        <Route path="/project-details/:category" element={<ProjectRequirementsPage />} />
        <Route path="/services" element={<ServicesPage />} />
        <Route path="/gallery" element={<GalleryPage />} />
        <Route path="/projects" element={<PublicProjectsPage />} />
        <Route path="/enquiry" element={<Navigate to="/ai-quotation" replace />} />
        <Route path="/ai-quotation" element={<AiQuotationEnquiryPage mode="ai" />} />
        <Route path="/contact" element={<ContactPage />} />
        <Route path="/login" element={<AuthFlowPage mode="login" />} />
        <Route path="/register" element={<AuthFlowPage mode="register" />} />
        <Route path="/portal" element={<CustomerPortalAuthPage />} />
      </Route>

      {/* Customer Portal */}
      <Route
        element={
          <PortalLayout
            portalTitle="Customer Portal"
            portalSubtitle="Sree Selvan Industries"
            navItems={CUSTOMER_NAV_ITEMS}
            roleLabel="Customer Portal"
            signInPath="/portal"
            notificationPath="/customer/notifications"
            publicWebsiteHref="/"
            publicWebsiteLabel="Public Website"
            portalSwitchLinks={[
              { label: "Customer Portal", to: "/customer/dashboard" },
            ]}
          />
        }
      >
        <Route path="/customer/dashboard" element={<CustomerDashboardPage />} />
        <Route path="/customer/profile" element={<CustomerProfilePage />} />
        <Route path="/customer/projects" element={<ProjectsWorkspacePage isCustomerPortal />} />
        <Route path="/customer/products" element={<ProductCatalogPage />} />
        <Route path="/customer/project-details/:category" element={<ProjectRequirementsPage />} />
        <Route path="/customer/enquiry" element={<Navigate to="/customer/ai-quotation" replace />} />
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

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
