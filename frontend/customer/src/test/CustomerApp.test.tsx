import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { phase4Api } from "@shared/api/phase4Api";
import { systemApi } from "@shared/api/systemApi";
import { AuthProvider } from "@shared/contexts/AuthContext";
import { PortalUiProvider } from "@shared/contexts/PortalUiContext";
import { CartProvider, computeCartLine } from "@/contexts/CartContext";
import { AppRouter } from "@/routes/AppRouter";
import { buildGPayUrl } from "@/utils/upiPayment";
import { productsApi } from "@shared/api/phase3Api";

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
          <CartProvider>
            <MemoryRouter initialEntries={[initialPath]}>
              <AppRouter />
            </MemoryRouter>
          </CartProvider>
        </PortalUiProvider>
      </AuthProvider>
    </QueryClientProvider>
  );
}

describe("Sree Selvan Industries Customer Application", () => {
  it("renders customer homepage without admin portal links or backend details", async () => {
    vi.spyOn(systemApi, "getPublicInfo").mockResolvedValue({
      companyName: "Sree Selvan Industries",
      tagline: "Smart Steel Fabrication & Business Management",
      address:
        "324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.",
      currency: "INR",
      currentPhase: "Production",
      publicSettings: {},
      availableRoles: ["CUSTOMER"],
      moduleRoadmap: [],
    });

    renderApp("/");

    expect(
      screen.getByRole("heading", { level: 1, name: /Sree Selvan Industries/i })
    ).toBeInTheDocument();
    expect(
      screen.getAllByText(/324, Nasiyanur Road, Narayanavalasu, Erode/i).length
    ).toBeGreaterThan(0);
    expect(screen.getByText(/Custom Fabrication & GST Billing/i)).toBeInTheDocument();
    expect(document.body.textContent).not.toMatch(/INDUSTRIX|Spring Boot|PostgreSQL|Database Connected|Admin Portal/i);

    const user = userEvent.setup();
    const dashboardBtn = screen.getByRole("button", { name: /^Dashboard$/i });
    await user.click(dashboardBtn);
    expect(screen.getByRole("menuitem", { name: /Customer Portal/i })).toBeInTheDocument();
    expect(screen.queryByRole("menuitem", { name: /Admin Portal/i })).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: /^Enquiry$/i })).not.toBeInTheDocument();
  });

  it("validates custom enquiry form on /ai-quotation", async () => {
    const user = userEvent.setup();
    renderApp("/ai-quotation");

    const submitBtn = screen.getByRole("button", {
      name: /Ask AI Agent & Calculate Cost|Validate Specifications/i,
    });
    await user.click(submitBtn);

    expect(
      await screen.findByText(/Full name is required/i)
    ).toBeInTheDocument();
    expect(
      screen.getByText(/Enter a valid 10-digit mobile number/i)
    ).toBeInTheDocument();
  });

  it("switches public navbar to compact hamburger mode when pill overflows and recovers", async () => {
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

      await user.click(screen.getByRole("button", { name: /Open navigation menu/i }));
      expect(screen.getByRole("navigation", { name: /Mobile navigation/i })).toBeInTheDocument();
      await user.keyboard("{Escape}");
      expect(screen.queryByRole("navigation", { name: /Mobile navigation/i })).not.toBeInTheDocument();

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

  it("displays category pricing modes and computes Step Rate cart lines accurately", () => {
    renderApp("/");

    expect(screen.getAllByText("Grill").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Kg").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Staircase").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Step Rate").length).toBeGreaterThan(0);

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

  it("hides backend details on AI quotation page and renders step-rate cost breakdown", async () => {
    const user = userEvent.setup();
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
      agentModel: "gemini-3.5-flash-lite (agent)",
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

      expect(screen.getByText(/Instant Fabrication Quote & Cost Estimate/i)).toBeInTheDocument();
      expect(document.body.textContent).not.toMatch(/gemini|deterministic|backend|tool agent/i);

      await user.type(screen.getByLabelText(/Your Name/i), "Ramesh");
      await user.type(screen.getByLabelText(/Mobile Number/i), "9842212345");
      await user.type(screen.getByLabelText(/Describe Your Requirement/i), "Need a 14-step MS staircase in Erode");
      await user.click(screen.getByRole("button", { name: /Ask AI Agent & Calculate Cost/i }));

      expect(await screen.findByText(/Estimated 14-step MS staircase/i)).toBeInTheDocument();
      expect(screen.getByText("Ready for Pricing")).toBeInTheDocument();
      expect(screen.getByText(/Staircase Step-Rate Estimate \(14 steps\)/i)).toBeInTheDocument();
      expect(screen.getByText("₹66,829.30")).toBeInTheDocument();
      expect(document.body.textContent).not.toMatch(/gemini|deterministic|Spec Extraction|Cost Calculator|READY_FOR_PRICING/i);
    } finally {
      startSpy.mockRestore();
    }
  });

  it("navigates from Grill and Staircase cards to category project details pages", async () => {
    const user = userEvent.setup();
    renderApp("/products");

    const staircaseLink = screen.getByRole("link", { name: /Staircase/i });
    await user.click(staircaseLink);

    expect(
      await screen.findByRole("heading", { level: 1, name: /Staircase Project Details/i })
    ).toBeInTheDocument();
    expect(screen.getByLabelText(/Number of Steps/i)).toBeInTheDocument();

    await user.click(screen.getByRole("link", { name: /^Grill$/i }));

    expect(
      await screen.findByRole("heading", { level: 1, name: /Grill Project Details/i })
    ).toBeInTheDocument();
    expect(screen.getByLabelText(/Est\. Weight \(Kg\)/i)).toBeInTheDocument();
  });

  it("opens Google Pay only without displaying UPI ID or QR code when clicking Pay Online", async () => {
    const gpayUrl = buildGPayUrl({ amount: 1234.5, note: "FP021 Gate" });
    expect(gpayUrl).toContain("pa=vikaash1805-1@okaxis");
    expect(gpayUrl).toContain("am=1234.50");
    expect(gpayUrl).toContain("cu=INR");
    expect(gpayUrl).toMatch(/^(tez:\/\/upi\/pay\?|intent:\/\/pay\?)/);

    const catSpy = vi.spyOn(productsApi, "listCategories").mockResolvedValue([]);
    const rawSpy = vi.spyOn(productsApi, "listRawMaterials").mockResolvedValue([]);
    const prodSpy = vi.spyOn(productsApi, "list").mockResolvedValue({
      items: [
        {
          id: "prod-gate-21",
          categoryId: "cat-gates",
          categoryName: "MS Gates",
          sku: "FP021",
          name: "MS Wood-Finish Diagonal Groove Sliding Gate",
          slug: "fp021-ms-wood-finish-diagonal-groove-sliding-gate",
          shortDescription: "Sliding gate",
          pricingMethod: "HYBRID",
          customizable: true,
          materialType: "Mild Steel",
          sizeSpec: "16 x 6 ft",
          thicknessMm: 2.5,
          defaultWidthFt: 10,
          defaultHeightFt: 6,
          estimatedWeightKg: 310,
          priceUnit: "Sq.ft. + Kg",
          purchasePrice: 430,
          sellingPrice: 550,
          pricePerKg: 130,
          pricePerSqft: 550,
          gstRatePercent: 18,
          hsnSacCode: "73089090",
          catalogGroup: "FINISHED",
          stockQuantity: 2,
          primaryImageUrl: "/images/catalog/gate-wood-diagonal-sliding.jpg",
          featured: true,
          active: true,
          createdAt: "2026-12-24T00:00:00Z",
        },
      ],
      page: 0,
      size: 100,
      totalElements: 1,
      totalPages: 1,
      hasNext: false,
    });

    try {
      const user = userEvent.setup();
      renderApp("/products");

      const payOnlineBtn = await screen.findByRole("button", { name: /Pay Online/i });
      await user.click(payOnlineBtn);

      const gpayLink = await screen.findByRole("link", { name: /with Google Pay/i });
      expect(gpayLink).toHaveAttribute("href", expect.stringContaining("pa=vikaash1805-1@okaxis"));
      expect(gpayLink.getAttribute("href")).toMatch(/^(tez:\/\/upi\/pay\?|intent:\/\/pay\?)/);

      expect(screen.queryByText(/vikaash1805-1@okaxis/i)).not.toBeInTheDocument();
      expect(screen.queryByAltText(/QR code/i)).not.toBeInTheDocument();
      expect(screen.queryByRole("link", { name: /PhonePe|Paytm|in UPI App/i })).not.toBeInTheDocument();
    } finally {
      catSpy.mockRestore();
      rawSpy.mockRestore();
      prodSpy.mockRestore();
    }
  });

  it("renders brochure contact details, QR code, proprietor card, and validates enquiry form on /contact", async () => {
    const user = userEvent.setup();
    renderApp("/contact");

    expect(
      screen.getByRole("heading", { level: 1, name: /Contact Sree Selvan Industries/i })
    ).toBeInTheDocument();
    expect(screen.getAllByText(/CRAFTING IRON WITH ELEGANCE/i).length).toBeGreaterThan(0);
    expect(
      screen.getAllByText(/324, Nasiyanur Road, Narayana Valasu, Erode-11\./i).length
    ).toBeGreaterThan(0);
    expect(screen.getAllByText(/\+91 98427 81843/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/98426 81843/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/sreeselvanindustriesssi@gmail\.com/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/sreeselvanindustries/i).length).toBeGreaterThan(0);
    expect(screen.getByAltText(/Scan QR code for Sree Selvan Industries/i)).toBeInTheDocument();
    expect(screen.getByText(/Lion\. S\. SELVARAJ/i)).toBeInTheDocument();
    expect(screen.getByText(/Lions Club of Erode Central/i)).toBeInTheDocument();
    expect(screen.getByText(/Erode District Steel Fabrication Association/i)).toBeInTheDocument();
    expect(screen.getByText(/JCI - Erode/i)).toBeInTheDocument();
    expect(
      screen.getByText(/We are proud of our significant role in the fabrication industry/i)
    ).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Send Enquiry/i }));
    expect(await screen.findByText(/Full name is required/i)).toBeInTheDocument();
    expect(screen.getByText(/Enter a valid 10-digit mobile number/i)).toBeInTheDocument();
  });

  it("renders enriched About, Services, and Gallery modules from brochure content", async () => {
    const user = userEvent.setup();

    const { unmount } = renderApp("/about");
    expect(screen.getByText(/Proprietor Message/i)).toBeInTheDocument();
    expect(screen.getAllByText(/Lion\. S\. SELVARAJ/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/Why Choose Us\?/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/Our Mission/i).length).toBeGreaterThan(0);
    unmount();

    const servicesRender = renderApp("/services");
    expect(screen.getAllByText(/^Grill Works$/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/^Helical Staircases$/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/^Compound Gates$/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/^Truss Works$/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/^Custom Fabrication$/i).length).toBeGreaterThan(0);
    servicesRender.unmount();

    renderApp("/gallery");
    expect(
      screen.getByRole("heading", { level: 1, name: /Fabrication Portfolio & Project Showcase/i })
    ).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: /^Helical Staircases$/i }));
    expect(screen.getByText(/Signature Helical Staircase/i)).toBeInTheDocument();
    expect(screen.queryByText(/Main Entrance Door Safety Grills/i)).not.toBeInTheDocument();
  });
});
