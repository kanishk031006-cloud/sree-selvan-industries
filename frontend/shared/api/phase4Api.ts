import { apiClient } from "@shared/api/client";
import type {
  ApiResponse,
  FinishingRate,
  LabourRate,
  PageResponse,
  PricingOverview,
  PricingRule,
  TransportRate,
} from "@shared/types/api";

export interface QuoteCalculationResult {
  areaSqftPerUnit: number;
  totalAreaSqft: number;
  areaRatePerSqft: number;
  materialAndFabricationCost: number;
  finishingCost: number;
  installationCost: number;
  wastageCost: number;
  transportCost: number;
  subtotalAmount: number;
  gstRatePercent: number;
  gstAmount: number;
  totalAmount: number;
  estimatedWeightKg: number;
  ratePerKg: number;
  weightBasedCost: number;
  areaBasedCost: number;
  dualComparisonTotalArea: number;
  dualComparisonTotalWeight: number;
  appliedCalculationMode: string;
}

export interface AiEnquirySummary {
  id: string;
  enquiryNumber: string;
  customerId: string;
  customerName: string;
  sourceChannel: string;
  status: string;
  productCategoryName: string | null;
  materialPreference: string | null;
  finishingPreference: string | null;
  installationRequired: boolean | null;
  deliveryLocationText: string | null;
  specValidated: boolean;
  extractedSpecs: Record<string, unknown>;
  createdAt: string;
}

export interface AgentStatus {
  enabled: boolean;
  provider: string;
  model: string;
  mode: "GEMINI_AGENT" | "DETERMINISTIC_AGENT" | string;
  tools: string[];
}

export interface StepQuoteEstimate {
  stepsPerUnit: number;
  quantity: number;
  totalSteps: number;
  stepRate: number;
  materialLabel: string;
  baseStepCost: number;
  wastageCost: number;
  finishingCost: number;
  installationCost: number;
  transportCost: number;
  subtotalAmount: number;
  gstRatePercent: number;
  gstAmount: number;
  totalAmount: number;
}

export interface AiEnquiryThread {
  enquiry: AiEnquirySummary;
  messages: {
    id: string;
    senderRole: "CUSTOMER" | "ASSISTANT" | "SYSTEM" | "STAFF";
    messageText: string;
    structuredData: Record<string, unknown> | null;
    createdAt: string;
  }[];
  estimatedQuote: QuoteCalculationResult | null;
  missingFields: string[];
  agentMode?: string | null;
  agentModel?: string | null;
  toolsUsed?: string[];
  stepQuote?: StepQuoteEstimate | null;
}

export const phase4Api = {
  async calculateQuote(payload: {
    productCategoryId?: string;
    productId?: string;
    widthFt: number;
    heightFt: number;
    quantity: number;
    materialPreference?: string;
    finishType?: string;
    installationRequired: boolean;
    distanceKm: number;
    calculationMode?: "AREA_BASED" | "MATERIAL_BASED" | "BOTH";
    estimatedWeightKg?: number;
  }): Promise<QuoteCalculationResult> {
    const res = await apiClient.post<ApiResponse<QuoteCalculationResult>>("/pricing/calculate", payload);
    return res.data.data;
  },
  async getPricingOverview(): Promise<PricingOverview> {
    const res = await apiClient.get<ApiResponse<PricingOverview>>("/pricing/overview");
    return res.data.data;
  },
  async createPricingRule(payload: {
    ruleCode: string;
    ruleName: string;
    productCategoryId?: string;
    pricingMethod: "AREA_BASED" | "MATERIAL_BASED" | "CUSTOM_OVERRIDE";
    areaRatePerSqft: number;
    wastagePercent?: number;
    gstRatePercent?: number;
    discountCapPercent?: number;
  }): Promise<PricingRule> {
    const res = await apiClient.post<ApiResponse<PricingRule>>("/pricing/rules", payload);
    return res.data.data;
  },
  async createLabourRate(payload: {
    rateCode: string;
    operationType: string;
    description: string;
    rateUnit: string;
    rateAmount: number;
  }): Promise<LabourRate> {
    const res = await apiClient.post<ApiResponse<LabourRate>>("/pricing/labour-rates", payload);
    return res.data.data;
  },
  async createFinishingRate(payload: {
    rateCode: string;
    finishType: string;
    description?: string;
    rateUnit: string;
    rateAmount: number;
  }): Promise<FinishingRate> {
    const res = await apiClient.post<ApiResponse<FinishingRate>>("/pricing/finishing-rates", payload);
    return res.data.data;
  },
  async createTransportRate(payload: {
    rateCode: string;
    vehicleType: string;
    minWeightKg: number;
    maxWeightKg: number;
    ratePerKgPerKm: number;
    minimumCharge: number;
    loadingCharge?: number;
    unloadingCharge?: number;
  }): Promise<TransportRate> {
    const res = await apiClient.post<ApiResponse<TransportRate>>("/pricing/transport-rates", payload);
    return res.data.data;
  },
  async getAgentStatus(): Promise<AgentStatus> {
    const res = await apiClient.get<ApiResponse<AgentStatus>>("/ai-quotations/agent-status");
    return res.data.data;
  },
  async startAiEnquiry(payload: {
    fullName?: string;
    phone?: string;
    productCategoryName?: string;
    materialPreference?: string;
    finishingPreference?: string;
    installationRequired?: boolean;
    deliveryLocationText?: string;
    message: string;
  }): Promise<AiEnquiryThread> {
    const res = await apiClient.post<ApiResponse<AiEnquiryThread>>("/ai-quotations/enquiries", payload, {
      timeout: 60000,
    });
    return res.data.data;
  },
  async sendFollowUp(enquiryId: string, message: string): Promise<AiEnquiryThread> {
    const res = await apiClient.post<ApiResponse<AiEnquiryThread>>(
      `/ai-quotations/enquiries/${enquiryId}/messages`,
      { message },
      { timeout: 60000 }
    );
    return res.data.data;
  },
  async listEnquiries(page = 0, size = 25): Promise<PageResponse<AiEnquirySummary>> {
    const res = await apiClient.get<ApiResponse<PageResponse<AiEnquirySummary>>>("/ai-quotations/enquiries", {
      params: { page, size },
    });
    return res.data.data;
  },
  async validateEnquiry(id: string): Promise<AiEnquirySummary> {
    const res = await apiClient.patch<ApiResponse<AiEnquirySummary>>(`/ai-quotations/enquiries/${id}/validate`);
    return res.data.data;
  },
};
