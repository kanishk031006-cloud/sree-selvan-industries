import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { phase4Api } from "@/api/phase4Api";
import { systemApi } from "@/api/systemApi";
import { AuthProvider } from "@/contexts/AuthContext";
import { computeCartLine } from "@/contexts/CartContext";
import { PortalUiProvider } from "@/contexts/PortalUiContext";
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

describe("Sree Selvan Industries Phase 1 Foundation", () => {
  it("renders official company branding, address, and never INDUSTRIX", async () => {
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
      currentPhase: "Phase 1: Architecture and Foundation",
      publicSettings: {},
      availableRoles: ["OWNER", "ADMIN", "MANAGER"],
      moduleRoadmap: [
        {
          module: "Architecture, PostgreSQL Schema & Design System",
          phase: "Phase 1",
          status: "COMPLETED",
        },
      ],
    });

    renderApp("/");

    expect(
      screen.getByRole("heading", { level: 1, name: /Sree Selvan Industries/i })
    ).toBeInTheDocument();
    expect(
      screen.getAllByText(/324, Nasiyanur Road, Narayanavalasu, Erode/i).length
    ).toBeGreaterThan(0);
    expect(document.body.textContent).not.toMatch(/INDUSTRIX/i);

    await waitFor(() => {
      expect(screen.getByText(/Database Connected/i)).toBeInTheDocument();
    });

    // Clicking Dashboard button displays Admin Portal and Customer Portal
    const user = userEvent.setup();
    const dashboardBtn = screen.getByRole("button", { name: /^Dashboard$/i });
    await user.click(dashboardBtn);
    expect(screen.getByRole("menuitem", { name: /Admin Portal/i })).toBeInTheDocument();
    expect(
      screen.getByRole("menuitem", { name: /Customer Portal/i })
    ).toBeInTheDocument();
  });

  it("requires admin@123 login before rendering Admin Dashboard telemetry", async () => {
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
      currentPhase: "Phase 1: Architecture and Foundation",
      publicSettings: {},
      availableRoles: ["OWNER", "ADMIN"],
      moduleRoadmap: [
        {
          module: "Architecture, PostgreSQL Schema & Design System",
          phase: "Phase 1",
          status: "COMPLETED",
        },
      ],
    });

    renderApp("/dashboard");

    // Displays only the login page initially
    expect(screen.queryByText("OPERATIONAL")).not.toBeInTheDocument();
    const usernameInput = screen.getByLabelText(/Username/i);
    const passwordInput = screen.getByLabelText(/^Password$/i);
    const loginBtn = screen.getByRole("button", { name: /^LOGIN$/i });

    await user.type(usernameInput, "admin@123");
    await user.type(passwordInput, "admin@123");
    await user.click(loginBtn);

    await waitFor(() => {
      expect(screen.getByText("OPERATIONAL")).toBeInTheDocument();
      expect(screen.getByText("OWNER")).toBeInTheDocument();
    });

    // Navigate back to public website and return to /dashboard -> should require login again
    const backLink = screen.getByRole("link", {
      name: /Sree Selvan Industries Smart Steel Fabrication/i,
    });
    await user.click(backLink);
    const dashboardBtn = screen.getByRole("button", { name: /^Dashboard$/i });
    await user.click(dashboardBtn);
    const adminPortalLink = await screen.findByRole("menuitem", { name: /Admin Portal/i });
    await user.click(adminPortalLink);

    expect(screen.getByLabelText(/Username/i)).toBeInTheDocument();
    expect(screen.queryByText("OPERATIONAL")).not.toBeInTheDocument();
  });

  it("validates custom enquiry form with Zod schema", async () => {
    const user = userEvent.setup();
    renderApp("/enquiry");

    const submitBtn = screen.getByRole("button", {
      name: /Validate Specifications/i,
    });
    await user.click(submitBtn);

    expect(
      await screen.findByText(/Full name is required/i)
    ).toBeInTheDocument();
    expect(
      screen.getByText(/Enter a valid 10-digit mobile number/i)
    ).toBeInTheDocument();
  });

  it("switches public navbar to compact hamburger mode when pill overflows and recovers when space is available", async () => {
    const user = userEvent.setup();
    const originalInnerWidth = window.innerWidth;
    let simulatedPillWidth = 1140;
    let simulatedScrollWidth = 1260;

    Object.defineProperty(window, "innerWidth", {
      configurable: true,
      writable: true,
      value: 1280,
    });

    const clientWidthSpy = vi
      .spyOn(HTMLElement.prototype, "clientWidth", "get")
      .mockImplementation(function (this: HTMLElement) {
        return this.tagName === "DIV" && this.className.includes("max-w-[84rem]") && this.className.includes("rounded-full")
          ? simulatedPillWidth
          : 0;
      });
    const scrollWidthSpy = vi
      .spyOn(HTMLElement.prototype, "scrollWidth", "get")
      .mockImplementation(function (this: HTMLElement) {
        return this.tagName === "DIV" && this.className.includes("max-w-[84rem]") && this.className.includes("rounded-full")
          ? simulatedScrollWidth
          : 0;
      });
    const rectSpy = vi
      .spyOn(HTMLElement.prototype, "getBoundingClientRect")
      .mockImplementation(function (this: HTMLElement) {
        const makeRect = (left: number, width: number) =>
          ({
            x: left,
            y: 16,
            left,
            top: 16,
            right: left + width,
            bottom: 76,
            width,
            height: 60,
            toJSON: () => ({}),
          }) as DOMRect;

        if (this.tagName === "DIV" && this.className.includes("max-w-[84rem]") && this.className.includes("rounded-full")) {
          return makeRect(16, simulatedPillWidth);
        }
        if (this.tagName === "NAV" && this.getAttribute("aria-label") === "Primary") {
          return makeRect(220, 620);
        }
        if (
          this.tagName === "DIV" &&
          this.className.includes("shrink-0") &&
          this.querySelector('button[aria-haspopup="menu"]') &&
          !this.querySelector("nav")
        ) {
          return makeRect(860, 340);
        }
        if (this.tagName === "A" && this.querySelector('img[alt="Sree Selvan Industries"]')) {
          return makeRect(28, 185);
        }
        return makeRect(0, 0);
      });

    try {
      renderApp("/");

      const nav = screen.getByRole("navigation", { name: /Primary/i });
      expect(nav).toHaveClass("hidden");
      expect(nav).not.toHaveClass("min-[1120px]:flex");

      const menuBtn = screen.getByRole("button", { name: /Open navigation menu/i });
      expect(menuBtn).not.toHaveClass("min-[1120px]:hidden");

      await user.click(menuBtn);
      expect(screen.getByRole("navigation", { name: /Mobile navigation/i })).toBeInTheDocument();
      expect(screen.getAllByRole("link", { name: /Request Quote/i }).length).toBeGreaterThanOrEqual(2);

      // Pressing Escape closes the mobile navigation drawer cleanly
      await user.keyboard("{Escape}");
      expect(screen.queryByRole("navigation", { name: /Mobile navigation/i })).not.toBeInTheDocument();

      // Simulate widening the viewport enough for the full desktop bar to fit
      window.innerWidth = 1440;
      simulatedPillWidth = 1320;
      simulatedScrollWidth = 1320;
      act(() => {
        window.dispatchEvent(new Event("resize"));
      });

      await waitFor(() => {
        expect(screen.getByRole("navigation", { name: /Primary/i })).toHaveClass("min-[1120px]:flex");
      });
    } finally {
      Object.defineProperty(window, "innerWidth", {
        configurable: true,
        writable: true,
        value: originalInnerWidth,
      });
      clientWidthSpy.mockRestore();
      scrollWidthSpy.mockRestore();
      rectSpy.mockRestore();
    }
  });

  it("displays standard category pricing modes and computes Step Rate cart lines accurately", () => {
    renderApp("/");

    expect(screen.getAllByText("Grill").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Kg").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Staircase").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Step Rate").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Compound Gate").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Sq.ft. + Kg").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Truss Work").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Sq.ft. Rate + Kg").length).toBeGreaterThan(0);

    const stepLine = computeCartLine({
      cartKey: "PRODUCT:stair-1",
      itemKind: "PRODUCT",
      skuOrCode: "FP013",
      name: "MS C-Channel Stringer Staircase",
      pricingUnit: "STEP",
      weightKg: 410,
      widthFt: 14,
      heightFt: 3.5,
      areaSqft: 49,
      steps: 10,
      quantity: 1,
      ratePerKg: 125,
      ratePerSqft: 620,
      sellingPrice: 3450,
      gstRatePercent: 18,
    });
    expect(stepLine.measureLabel).toBe("10 Step(s)");
    expect(stepLine.lineSubtotal).toBe(34500);
    expect(stepLine.lineTotal).toBe(40710);
  });

  it("renders AI quotation agent status, tool badges, and step-rate cost breakdown", async () => {
    const user = userEvent.setup();
    const statusSpy = vi.spyOn(phase4Api, "getAgentStatus").mockResolvedValue({
      enabled: true,
      provider: "gemini",
      model: "gemini-2.5-flash",
      mode: "GEMINI_AGENT",
      tools: ["lookup_catalog_and_rates", "update_enquiry_specs", "calculate_fabrication_cost"],
    });
    const startSpy = vi.spyOn(phase4Api, "startAiEnquiry").mockResolvedValue({
      enquiry: {
        id: "enq-1",
        enquiryNumber: "ENQ-2026-001",
        customerId: "cust-1",
        customerName: "Ramesh",
        sourceChannel: "WEB_AI_CHAT",
        status: "READY_FOR_PRICING",
        productCategoryName: "Steel Staircase (Step Rate)",
        materialPreference: "Mild Steel (MS)",
        finishingPreference: "Powder Coating",
        installationRequired: true,
        deliveryLocationText: "Erode, Tamil Nadu",
        specValidated: false,
        extractedSpecs: { billingMode: "Step Rate", steps: 14 },
        createdAt: "2026-12-21T06:00:00Z",
      },
      messages: [
        {
          id: "m-1",
          senderRole: "CUSTOMER",
          messageText: "Need a 14-step MS staircase in Erode",
          structuredData: null,
          createdAt: "2026-12-21T06:00:00Z",
        },
        {
          id: "m-2",
          senderRole: "ASSISTANT",
          messageText: "Estimated 14-step MS staircase at ₹3,450/step using workshop rates.",
          structuredData: {
            agentMode: "GEMINI_AGENT",
            toolsUsed: ["update_enquiry_specs", "calculate_fabrication_cost"],
          },
          createdAt: "2026-12-21T06:00:01Z",
        },
      ],
      estimatedQuote: null,
      missingFields: [],
      agentMode: "GEMINI_AGENT",
      agentModel: "gemini-2.5-flash (agent)",
      toolsUsed: ["update_enquiry_specs", "calculate_fabrication_cost"],
      stepQuote: {
        stepsPerUnit: 14,
        quantity: 1,
        totalSteps: 14,
        stepRate: 3450,
        materialLabel: "Mild Steel (MS)",
        baseStepCost: 48300,
        wastageCost: 2415,
        finishingCost: 2205,
        installationCost: 2695,
        transportCost: 1020,
        subtotalAmount: 56635,
        gstRatePercent: 18,
        gstAmount: 10194.3,
        totalAmount: 66829.3,
      },
    });

    try {
      renderApp("/ai-quotation");

      expect(await screen.findByText(/AI Agent Active · gemini-2.5-flash/i)).toBeInTheDocument();

      await user.type(screen.getByLabelText(/Your Name/i), "Ramesh");
      await user.type(screen.getByLabelText(/Mobile Number/i), "9842212345");
      await user.type(screen.getByLabelText(/Describe Your Requirement/i), "Need a 14-step MS staircase in Erode");
      await user.click(screen.getByRole("button", { name: /Ask AI Agent & Calculate Cost/i }));

      expect(await screen.findByText(/Estimated 14-step MS staircase/i)).toBeInTheDocument();
      expect(screen.getByText("Spec Extraction")).toBeInTheDocument();
      expect(screen.getByText("Cost Calculator")).toBeInTheDocument();
      expect(screen.getByText(/Staircase Step-Rate Estimate \(14 steps\)/i)).toBeInTheDocument();
      expect(screen.getByText("₹66,829.30")).toBeInTheDocument();
    } finally {
      statusSpy.mockRestore();
      startSpy.mockRestore();
    }
  });
});
