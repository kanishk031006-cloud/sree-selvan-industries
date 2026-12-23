import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { customersApi, projectsApi } from "@shared/api/phase2Api";
import { reportsApi } from "@shared/api/erpApi";
import { systemApi } from "@shared/api/systemApi";
import { AuthProvider } from "@shared/contexts/AuthContext";
import { PortalUiProvider } from "@shared/contexts/PortalUiContext";
import { AppRouter } from "@/routes/AppRouter";

function renderApp(initialPath = "/") {
  sessionStorage.clear();
  localStorage.clear();
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <PortalUiProvider>
          <MemoryRouter initialEntries={[initialPath]}>
            <AppRouter />
          </MemoryRouter>
        </PortalUiProvider>
      </AuthProvider>
    </QueryClientProvider>
  );
}

describe("Sree Selvan Industries Admin Application", () => {
  it("renders Admin Login as the entry point at / and opens dashboard after login", async () => {
    const user = userEvent.setup();
    vi.spyOn(systemApi, "getHealth").mockResolvedValue({
      applicationName: "Sree Selvan Industries",
      status: "OPERATIONAL",
      databaseStatus: "UP",
      configuredRolesCount: 8,
      configuredSettingsCount: 7,
      activeProfiles: ["dev"],
      serverTimeUtc: "2026-12-10T03:30:00Z",
    });
    vi.spyOn(systemApi, "getPublicInfo").mockResolvedValue({
      companyName: "Sree Selvan Industries",
      tagline: "Smart Steel Fabrication & Business Management",
      address:
        "324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.",
      currency: "INR",
      currentPhase: "Production",
      publicSettings: {},
      availableRoles: ["OWNER", "ADMIN"],
      moduleRoadmap: [
        {
          module: "Core Business Operations",
          phase: "Phase 1",
          status: "COMPLETED",
        },
      ],
    });
    vi.spyOn(reportsApi, "overview").mockResolvedValue({
      totalCustomers: 10,
      totalProducts: 30,
      totalRawMaterials: 15,
      lowStockMaterialsCount: 2,
      rawMaterialInventoryValue: 250000,
      totalQuotations: 5,
      approvedQuotations: 3,
      totalOrders: 4,
      activeWorkOrders: 2,
      totalDeliveries: 2,
      totalBilledRevenue: 500000,
      totalGstCollected: 90000,
      totalCollectedPayments: 400000,
      outstandingReceivables: 100000,
      ordersByStatus: {},
      workOrdersByStage: {},
    });

    renderApp("/");

    expect(screen.getByRole("heading", { name: /Admin Login/i })).toBeInTheDocument();
    expect(screen.queryByText("OPERATIONAL")).not.toBeInTheDocument();
    expect(document.body.textContent).not.toMatch(/Customer Portal|Request Quote/i);

    await user.type(screen.getByLabelText(/Username/i), "admin@123");
    await user.type(screen.getByLabelText(/^Password$/i), "admin@123");
    await user.click(screen.getByRole("button", { name: /^LOGIN$/i }));

    await waitFor(() => {
      expect(screen.getByText("OPERATIONAL")).toBeInTheDocument();
      expect(screen.getByText("OWNER")).toBeInTheDocument();
    });
    expect(document.body.textContent).not.toMatch(/Spring Boot|PostgreSQL|Flyway|RBAC|Phase 2|Phase 3/i);
  });

  it("blocks unauthenticated direct access to /dashboard", () => {
    renderApp("/dashboard");
    expect(screen.getByRole("heading", { name: /Admin Login/i })).toBeInTheDocument();
  });

  it("opens Staff & Owner Sign In without self-registration or owner setup", async () => {
    const user = userEvent.setup();
    renderApp("/");
    await user.type(screen.getByLabelText(/Username/i), "admin@123");
    await user.type(screen.getByLabelText(/^Password$/i), "admin@123");
    await user.click(screen.getByRole("button", { name: /^LOGIN$/i }));

    const signInLink = await screen.findByRole("link", { name: /Staff Sign In/i });
    expect(screen.queryByRole("link", { name: /Register/i })).not.toBeInTheDocument();
    await user.click(signInLink);

    expect(await screen.findByRole("heading", { name: /Staff & Owner Sign In/i })).toBeInTheDocument();
    expect(screen.getByLabelText(/Email or Mobile Number/i)).toBeInTheDocument();
    expect(document.body.textContent).not.toMatch(/Owner Setup|Create Owner Account/i);
  });

  it("allows admin to manually add an offline project with a new customer", async () => {
    const user = userEvent.setup();
    const createCustomerSpy = vi.spyOn(customersApi, "create").mockResolvedValue({
      id: "cust-offline-1",
      userId: null,
      customerCode: "CUS-2026-101",
      customerType: "INDIVIDUAL",
      isGuest: false,
      fullName: "Karthik Sundaram",
      businessName: null,
      customerCategory: null,
      email: null,
      phone: "9842211223",
      alternatePhone: null,
      gstNumber: null,
      panNumber: null,
      hasCustomPricing: false,
      outstandingBalance: 0,
      active: true,
      createdAt: "2026-12-23T14:00:00Z",
    });
    const createProjectSpy = vi.spyOn(projectsApi, "create").mockResolvedValue({
      id: "prj-offline-1",
      customerId: "cust-offline-1",
      customerName: "Karthik Sundaram",
      projectCode: "PRJ-2026-101",
      projectName: "Perundurai Villa Compound Gate",
      projectType: "Compound Gate",
      siteAddressId: null,
      siteEngineer: "Senthil",
      sitePhone: "9842211223",
      expectedStart: "2026-12-24",
      expectedEnd: "2027-01-10",
      status: "ACTIVE",
      notes: "[Offline Source: Walk-in Workshop Visit]\n12x6 ft MS gate",
      createdAt: "2026-12-23T14:00:01Z",
    });
    const updateProjectSpy = vi.spyOn(projectsApi, "update").mockResolvedValue({
      id: "prj-offline-1",
      customerId: "cust-offline-1",
      customerName: "Karthik Sundaram",
      projectCode: "PRJ-2026-101",
      projectName: "Perundurai Villa Compound Gate",
      projectType: "Compound Gate",
      siteAddressId: null,
      siteEngineer: "Senthil",
      sitePhone: "9842211223",
      expectedStart: "2026-12-24",
      expectedEnd: "2027-01-10",
      status: "COMPLETED",
      notes: "[Offline Source: Walk-in Workshop Visit]\n12x6 ft MS gate",
      createdAt: "2026-12-23T14:00:01Z",
    });

    try {
      renderApp("/");
      await user.type(screen.getByLabelText(/Username/i), "admin@123");
      await user.type(screen.getByLabelText(/^Password$/i), "admin@123");
      await user.click(screen.getByRole("button", { name: /^LOGIN$/i }));

      const addProjectLink = await screen.findByRole("link", { name: /Add Project/i });
      await user.click(addProjectLink);

      expect(await screen.findByRole("heading", { name: /Add Offline Project/i })).toBeInTheDocument();

      await user.type(screen.getByLabelText(/Customer Name/i), "Karthik Sundaram");
      await user.type(screen.getByLabelText(/Mobile Number/i), "9842211223");
      await user.type(screen.getByLabelText(/Project Name/i), "Perundurai Villa Compound Gate");
      await user.selectOptions(screen.getByLabelText(/Project Category \/ Type/i), "Compound Gate");
      await user.selectOptions(screen.getByLabelText(/Project Status/i), "COMPLETED");
      await user.type(screen.getByLabelText(/Site Engineer/i), "Senthil");
      await user.type(screen.getByLabelText(/Scope, Measurements/i), "12x6 ft MS gate");

      await user.click(screen.getByRole("button", { name: /Save Offline Project/i }));

      expect(await screen.findByText(/Offline Project Saved Successfully/i)).toBeInTheDocument();
      expect(screen.getByText("PRJ-2026-101")).toBeInTheDocument();
      expect(createCustomerSpy).toHaveBeenCalledTimes(1);
      expect(createProjectSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          customerId: "cust-offline-1",
          projectName: "Perundurai Villa Compound Gate",
          projectType: "Compound Gate",
        })
      );
      expect(updateProjectSpy).toHaveBeenCalledWith(
        "prj-offline-1",
        expect.objectContaining({ status: "COMPLETED" })
      );
    } finally {
      createCustomerSpy.mockRestore();
      createProjectSpy.mockRestore();
      updateProjectSpy.mockRestore();
    }
  });

  it("opens notification popover without locking body scroll and navigates to Notification Center", async () => {
    const user = userEvent.setup();
    renderApp("/");
    await user.type(screen.getByLabelText(/Username/i), "admin@123");
    await user.type(screen.getByLabelText(/^Password$/i), "admin@123");
    await user.click(screen.getByRole("button", { name: /^LOGIN$/i }));

    const bellBtn = await screen.findByRole("button", { name: /Notification centre/i });
    await user.click(bellBtn);

    expect(bellBtn).toHaveAttribute("aria-expanded", "true");
    expect(document.body).not.toHaveAttribute("data-scroll-locked");
    expect(document.body.style.pointerEvents).not.toBe("none");

    const openCenterLink = await screen.findByRole("menuitem", { name: /Open Notification Center/i });
    await user.click(openCenterLink);

    expect(await screen.findByRole("heading", { name: /Notification Center/i })).toBeInTheDocument();
  });
});
