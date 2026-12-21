import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { Bot, Calculator, CheckCircle2, Loader2, RotateCcw, Send, Sparkles, Wrench } from "lucide-react";
import { phase4Api, type AiEnquiryThread, type QuoteCalculationResult } from "@/api/phase4Api";
import { CATEGORY_PRICING_BASIS } from "@/components/common/CategoryPricingBasis";
import { useAuth } from "@/contexts/AuthContext";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";

const TOOL_LABELS: Record<string, string> = {
  lookup_catalog_and_rates: "Catalog & Rates Lookup",
  update_enquiry_specs: "Spec Extraction",
  calculate_fabrication_cost: "Cost Calculator",
};

const QUICK_REFINEMENTS = [
  "Compare with SS 304",
  "Add powder coating",
  "Include installation",
  "Add 25 km transport",
];

function formatInr(value: number | string | null | undefined): string {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return "0.00";
  return num.toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

export function AiQuotationEnquiryPage({ mode = "ai" }: { mode?: "ai" | "enquiry" }) {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState<"ai" | "calculator">("ai");

  const agentStatusQuery = useQuery({
    queryKey: ["ai-agent-status"],
    queryFn: () => phase4Api.getAgentStatus(),
    retry: false,
  });
  const agentStatus = agentStatusQuery.data;
  const isStaff = Boolean(user?.roles?.some((r) => ["OWNER", "ADMIN", "MANAGER"].includes(r)));

  // AI Chat / Enquiry state
  const [fullName, setFullName] = useState(user?.fullName ?? "");
  const [phone, setPhone] = useState(user?.phone ?? "");
  const [message, setMessage] = useState("");
  const [fieldErrors, setFieldErrors] = useState<{ fullName?: string; phone?: string; message?: string }>({});
  const [followUp, setFollowUp] = useState("");
  const [thread, setThread] = useState<AiEnquiryThread | null>(null);
  const [aiError, setAiError] = useState<string | null>(null);
  const [aiLoading, setAiLoading] = useState(false);

  // Deterministic Calculator state
  const [workCategory, setWorkCategory] = useState<"GENERAL" | "GRILL" | "STAIRCASE" | "COMPOUND_GATE" | "TRUSS_WORK">("GENERAL");
  const [stairSteps, setStairSteps] = useState("14");
  const [stepRateInr, setStepRateInr] = useState("3450");
  const [widthFt, setWidthFt] = useState("14");
  const [heightFt, setHeightFt] = useState("6.5");
  const [quantity, setQuantity] = useState("1");
  const [materialPreference, setMaterialPreference] = useState("Mild Steel (MS)");
  const [finishType, setFinishType] = useState("Powder Coating");
  const [installationRequired, setInstallationRequired] = useState(true);
  const [distanceKm, setDistanceKm] = useState("15");
  const [calculationMode, setCalculationMode] = useState<"BOTH" | "AREA_BASED" | "MATERIAL_BASED">("BOTH");
  const [estimatedWeightKg, setEstimatedWeightKg] = useState("");
  const [calcResult, setCalcResult] = useState<QuoteCalculationResult | null>(null);
  const [calcLoading, setCalcLoading] = useState(false);

  const handleSelectWorkCategory = (
    cat: "GENERAL" | "GRILL" | "STAIRCASE" | "COMPOUND_GATE" | "TRUSS_WORK"
  ) => {
    setWorkCategory(cat);
    if (cat === "GRILL") {
      setCalculationMode("MATERIAL_BASED");
    } else if (cat === "COMPOUND_GATE" || cat === "TRUSS_WORK") {
      setCalculationMode("BOTH");
    } else if (cat === "STAIRCASE") {
      setCalculationMode("AREA_BASED");
    }
  };

  const handleStartAi = async (e: React.FormEvent) => {
    e.preventDefault();
    setAiError(null);
    if (!user) {
      const errors: { fullName?: string; phone?: string; message?: string } = {};
      if (fullName.trim().length < 2) {
        errors.fullName = "Full name is required";
      }
      if (!/^[0-9+\-\s]{10,15}$/.test(phone.trim())) {
        errors.phone = "Enter a valid 10-digit mobile number";
      }
      if (message.trim().length < 5) {
        errors.message = "Please describe your fabrication requirement";
      }
      setFieldErrors(errors);
      if (Object.keys(errors).length > 0) {
        return;
      }
    }
    setFieldErrors({});
    setAiLoading(true);
    try {
      const res = await phase4Api.startAiEnquiry({
        fullName: user ? undefined : fullName,
        phone: user ? undefined : phone,
        message,
      });
      setThread(res);
      setMessage("");
    } catch (err) {
      setAiError(err instanceof Error ? err.message : "Failed to process AI enquiry");
    } finally {
      setAiLoading(false);
    }
  };

  const sendFollowUpText = async (text: string) => {
    if (!thread || !text.trim() || aiLoading) return;
    setAiError(null);
    setAiLoading(true);
    try {
      const res = await phase4Api.sendFollowUp(thread.enquiry.id, text);
      setThread(res);
      setFollowUp("");
    } catch (err) {
      setAiError(err instanceof Error ? err.message : "Failed to send follow-up");
    } finally {
      setAiLoading(false);
    }
  };

  const handleFollowUp = async (e: React.FormEvent) => {
    e.preventDefault();
    await sendFollowUpText(followUp);
  };

  const handleResetThread = () => {
    setThread(null);
    setMessage("");
    setFollowUp("");
    setAiError(null);
    setFieldErrors({});
  };

  const handleCalculate = async (e: React.FormEvent) => {
    e.preventDefault();
    setCalcLoading(true);
    try {
      const res = await phase4Api.calculateQuote({
        widthFt: Number(widthFt),
        heightFt: Number(heightFt),
        quantity: Number(quantity),
        materialPreference,
        finishType,
        installationRequired,
        distanceKm: Number(distanceKm),
        calculationMode,
        estimatedWeightKg: estimatedWeightKg.trim() ? Number(estimatedWeightKg) : undefined,
      });
      setCalcResult(res);
    } finally {
      setCalcLoading(false);
    }
  };

  return (
    <div
      className="relative min-h-[calc(100vh-4rem)] bg-cover bg-center bg-no-repeat py-6 sm:py-12"
      style={{ backgroundImage: "url('/images/steel-rebars-bg.jpg')" }}
    >
      <div className="absolute inset-0 bg-gradient-to-b from-[#0B1120]/85 via-[#0F172A]/80 to-[#0B1120]/90" />

      <div className="relative z-10 mx-auto max-w-6xl space-y-6 px-4 sm:space-y-8">
        {/* Hero Header */}
        <div className="flex flex-wrap items-end justify-between gap-4 text-white">
          <div className="max-w-2xl space-y-2">
            <div className="flex flex-wrap items-center gap-2">
              <Badge className="border border-amber-400/40 bg-amber-500/20 text-amber-200">
                <Sparkles className="mr-1.5 h-3.5 w-3.5" />
                AI-Assisted Fabrication Intake &amp; Deterministic Pricing
              </Badge>
              {agentStatus && (
                <Badge
                  className={
                    agentStatus.mode === "GEMINI_AGENT"
                      ? "border border-emerald-400/40 bg-emerald-500/20 text-emerald-200"
                      : "border border-sky-400/40 bg-sky-500/20 text-sky-200"
                  }
                >
                  <Bot className="mr-1.5 h-3.5 w-3.5" />
                  {agentStatus.mode === "GEMINI_AGENT"
                    ? `AI Agent Active · ${agentStatus.model}`
                    : "Deterministic Cost Agent"}
                </Badge>
              )}
            </div>
            <h1 className="text-2xl font-bold tracking-tight sm:text-4xl">
              {mode === "ai" ? "AI Steel Quotation Agent" : "Custom Fabrication Enquiry & Estimator"}
            </h1>
            <p className="text-sm text-slate-300">
              Chat in plain language (English or Tanglish like &ldquo;14x6.5 adi gate&rdquo; or &ldquo;15 steps staircase&rdquo;) — our AI quotation agent looks up live workshop rates and runs backend cost tools for accurate GST estimates.
            </p>
          </div>

          <div className="flex w-full gap-2 rounded-lg border border-white/15 bg-white/10 p-1 backdrop-blur-md sm:w-auto">
            <Button
              size="sm"
              variant={activeTab === "ai" ? "default" : "ghost"}
              className={`flex-1 sm:flex-initial ${activeTab === "ai" ? "" : "text-slate-200 hover:bg-white/10 hover:text-white"}`}
              onClick={() => setActiveTab("ai")}
            >
              <Bot className="mr-1.5 h-4 w-4" />
              AI Spec Assistant
            </Button>
            <Button
              size="sm"
              variant={activeTab === "calculator" ? "default" : "ghost"}
              className={`flex-1 sm:flex-initial ${activeTab === "calculator" ? "" : "text-slate-200 hover:bg-white/10 hover:text-white"}`}
              onClick={() => setActiveTab("calculator")}
            >
              <Calculator className="mr-1.5 h-4 w-4" />
              Instant Calculator
            </Button>
          </div>
        </div>

        {activeTab === "ai" ? (
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
            {/* Conversational Intake */}
            <Card className="border-white/15 bg-white/95 shadow-2xl backdrop-blur-md lg:col-span-2">
              <CardHeader>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <CardTitle className="flex items-center gap-2 text-lg">
                    <Bot className="h-5 w-5 text-[#2563EB]" />
                    {thread ? `Enquiry ${thread.enquiry.enquiryNumber}` : "Start Your Fabrication Enquiry"}
                  </CardTitle>
                  {thread && (
                    <Button type="button" size="sm" variant="outline" onClick={handleResetThread}>
                      <RotateCcw className="mr-1.5 h-3.5 w-3.5" />
                      New Quote
                    </Button>
                  )}
                </div>
                <CardDescription>
                  Example: &ldquo;Need a 14x6.5 ft MS compound gate with powder coating and installation in Erode&rdquo; or &ldquo;15 steps MS staircase in Erode&rdquo;
                </CardDescription>
              </CardHeader>
              <CardContent className="space-y-4">
                {aiError && (
                  <p className="rounded-md border border-[#FECACA] bg-[#FEF2F2] p-3 text-xs text-[#B91C1C]">
                    {aiError}
                  </p>
                )}

                {!thread ? (
                  <form onSubmit={handleStartAi} noValidate className="space-y-4">
                    {!user && (
                      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                        <div className="space-y-1.5">
                          <Label htmlFor="aiName">Your Name</Label>
                          <Input
                            id="aiName"
                            value={fullName}
                            onChange={(e) => setFullName(e.target.value)}
                            placeholder="e.g. Ramesh Kumar"
                          />
                          {fieldErrors.fullName && (
                            <p className="text-xs text-[#DC2626]">{fieldErrors.fullName}</p>
                          )}
                        </div>
                        <div className="space-y-1.5">
                          <Label htmlFor="aiPhone">Mobile Number</Label>
                          <Input
                            id="aiPhone"
                            value={phone}
                            onChange={(e) => setPhone(e.target.value)}
                            placeholder="10-digit mobile"
                          />
                          {fieldErrors.phone && (
                            <p className="text-xs text-[#DC2626]">{fieldErrors.phone}</p>
                          )}
                        </div>
                      </div>
                    )}
                    <div className="space-y-1.5">
                      <p className="text-[11px] font-semibold uppercase tracking-wide text-[#64748B]">
                        Standard Category Billing (Tap to prefill example)
                      </p>
                      <div className="grid grid-cols-2 gap-1.5 sm:grid-cols-4">
                        {CATEGORY_PRICING_BASIS.map((item) => (
                          <button
                            key={item.key}
                            type="button"
                            onClick={() => setMessage(item.aiPromptSample)}
                            className="flex items-center justify-between gap-1 rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-2 text-left text-xs transition hover:border-orange-400 hover:bg-orange-50/70"
                          >
                            <span className="font-semibold text-[#0F172A]">{item.category}</span>
                            <span className="rounded bg-orange-100 px-1.5 py-0.5 text-[10px] font-semibold text-orange-800">
                              {item.unitLabel}
                            </span>
                          </button>
                        ))}
                      </div>
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor="aiMessage">Describe Your Requirement</Label>
                      <Textarea
                        id="aiMessage"
                        rows={4}
                        value={message}
                        onChange={(e) => setMessage(e.target.value)}
                        placeholder="Describe product type, dimensions (width x height in ft), MS or SS 304, finish, installation, and city..."
                      />
                      {fieldErrors.message && (
                        <p className="text-xs text-[#DC2626]">{fieldErrors.message}</p>
                      )}
                    </div>
                    <Button type="submit" disabled={aiLoading} className="w-full sm:w-auto">
                      {aiLoading ? (
                        <Loader2 className="mr-1.5 h-4 w-4 animate-spin" />
                      ) : (
                        <Send className="mr-1.5 h-4 w-4" />
                      )}
                      {aiLoading
                        ? "AI Agent Calculating Cost..."
                        : mode === "enquiry"
                          ? "Validate Specifications & Estimate"
                          : "Ask AI Agent & Calculate Cost"}
                    </Button>
                  </form>
                ) : (
                  <div className="space-y-4">
                    <div className="max-h-96 space-y-3 overflow-y-auto rounded-lg border border-[#E2E8F0] bg-[#F8FAFC] p-3 sm:p-4">
                      {thread.messages.map((m) => {
                        const tools =
                          m.senderRole !== "CUSTOMER" && Array.isArray(m.structuredData?.toolsUsed)
                            ? (m.structuredData.toolsUsed as string[])
                            : [];
                        const msgAgentMode =
                          m.senderRole !== "CUSTOMER" && typeof m.structuredData?.agentMode === "string"
                            ? m.structuredData.agentMode
                            : null;
                        return (
                          <div
                            key={m.id}
                            className={`rounded-lg p-3 text-sm ${
                              m.senderRole === "CUSTOMER"
                                ? "ml-4 bg-[#2563EB] text-white sm:ml-8"
                                : "mr-2 border border-[#E2E8F0] bg-white text-[#0F172A] sm:mr-8"
                            }`}
                          >
                            <div className="flex flex-wrap items-center justify-between gap-2">
                              <p className="text-[11px] font-semibold opacity-75">
                                {m.senderRole === "CUSTOMER" ? "You" : "Sree Selvan AI Quotation Agent"}
                              </p>
                              {msgAgentMode && (
                                <span
                                  className={`rounded px-1.5 py-0.5 text-[10px] font-semibold ${
                                    msgAgentMode === "GEMINI_AGENT"
                                      ? "bg-emerald-50 text-emerald-700"
                                      : "bg-slate-100 text-slate-600"
                                  }`}
                                >
                                  {msgAgentMode === "GEMINI_AGENT" ? "Gemini Tool Agent" : "Deterministic Engine"}
                                </span>
                              )}
                            </div>
                            <p className="mt-1 whitespace-pre-line break-words leading-relaxed">{m.messageText}</p>
                            {tools.length > 0 && (
                              <div className="mt-2 flex flex-wrap gap-1 border-t border-slate-100 pt-2">
                                {tools.map((t) => (
                                  <span
                                    key={t}
                                    className="inline-flex items-center gap-1 rounded-full bg-orange-50 px-2 py-0.5 text-[10px] font-medium text-orange-800"
                                  >
                                    <Wrench className="h-2.5 w-2.5" />
                                    {TOOL_LABELS[t] ?? t}
                                  </span>
                                ))}
                              </div>
                            )}
                          </div>
                        );
                      })}
                      {aiLoading && (
                        <div className="mr-4 flex items-center gap-2 rounded-lg border border-dashed border-orange-300 bg-orange-50/70 p-3 text-xs font-medium text-orange-900 sm:mr-8">
                          <Loader2 className="h-4 w-4 shrink-0 animate-spin text-[#F97316]" />
                          <span>AI Agent is checking catalog rates and calculating your updated cost...</span>
                        </div>
                      )}
                    </div>

                    <div className="flex flex-wrap gap-1.5">
                      {QUICK_REFINEMENTS.map((chip) => (
                        <button
                          key={chip}
                          type="button"
                          disabled={aiLoading}
                          onClick={() => void sendFollowUpText(chip)}
                          className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-medium text-[#334155] transition hover:border-orange-400 hover:bg-orange-50 hover:text-orange-800 disabled:opacity-50"
                        >
                          {chip}
                        </button>
                      ))}
                    </div>

                    <form onSubmit={handleFollowUp} className="flex gap-2">
                      <Input
                        value={followUp}
                        onChange={(e) => setFollowUp(e.target.value)}
                        placeholder="Refine size, steps, kg, finish, SS/MS, or km..."
                        required
                      />
                      <Button type="submit" disabled={aiLoading} className="shrink-0">
                        {aiLoading ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
                      </Button>
                    </form>
                  </div>
                )}
              </CardContent>
            </Card>

            {/* Live Extracted Specs & Estimate */}
            <Card className="border-white/15 bg-white/95 shadow-2xl backdrop-blur-md">
              <CardHeader>
                <CardTitle className="text-base">Extracted Specifications &amp; Estimate</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4 text-sm">
                {!thread ? (
                  <p className="text-xs text-[#64748B]">
                    Submit your requirement to see extracted dimensions, material specs, and an instant GST estimate.
                  </p>
                ) : (
                  <>
                    <div className="space-y-1.5 rounded-lg border border-[#E2E8F0] bg-[#F8FAFC] p-3 text-xs">
                      <div className="flex items-center justify-between gap-3">
                        <span className="text-[#64748B]">Status</span>
                        <Badge variant={thread.missingFields.length === 0 ? "success" : "warning"}>
                          {thread.enquiry.status}
                        </Badge>
                      </div>
                      <div className="flex justify-between gap-3">
                        <span className="text-[#64748B]">Category</span>
                        <span className="text-right font-medium">{thread.enquiry.productCategoryName ?? "—"}</span>
                      </div>
                      {Boolean(thread.enquiry.extractedSpecs?.billingMode) && (
                        <div className="flex justify-between gap-3">
                          <span className="text-[#64748B]">Billing Basis</span>
                          <span className="text-right font-semibold text-[#F97316]">
                            {String(thread.enquiry.extractedSpecs.billingMode)}
                          </span>
                        </div>
                      )}
                      {Boolean(thread.enquiry.extractedSpecs?.widthFt && thread.enquiry.extractedSpecs?.heightFt) && (
                        <div className="flex justify-between gap-3">
                          <span className="text-[#64748B]">Dimensions</span>
                          <span className="text-right font-medium">
                            {String(thread.enquiry.extractedSpecs.widthFt)} × {String(thread.enquiry.extractedSpecs.heightFt)} ft
                            {thread.enquiry.extractedSpecs.quantity ? ` (Qty ${String(thread.enquiry.extractedSpecs.quantity)})` : ""}
                          </span>
                        </div>
                      )}
                      {Boolean(thread.enquiry.extractedSpecs?.steps) && (
                        <div className="flex justify-between gap-3">
                          <span className="text-[#64748B]">Steps</span>
                          <span className="text-right font-medium">{String(thread.enquiry.extractedSpecs.steps)} steps</span>
                        </div>
                      )}
                      {Boolean(thread.enquiry.extractedSpecs?.estimatedWeightKg) && (
                        <div className="flex justify-between gap-3">
                          <span className="text-[#64748B]">Weight</span>
                          <span className="text-right font-medium">{String(thread.enquiry.extractedSpecs.estimatedWeightKg)} kg</span>
                        </div>
                      )}
                      <div className="flex justify-between gap-3">
                        <span className="text-[#64748B]">Material</span>
                        <span className="text-right font-medium">{thread.enquiry.materialPreference ?? "—"}</span>
                      </div>
                      <div className="flex justify-between gap-3">
                        <span className="text-[#64748B]">Finish</span>
                        <span className="text-right font-medium">{thread.enquiry.finishingPreference ?? "—"}</span>
                      </div>
                      <div className="flex justify-between gap-3">
                        <span className="text-[#64748B]">Location</span>
                        <span className="text-right font-medium">{thread.enquiry.deliveryLocationText ?? "—"}</span>
                      </div>
                      {Boolean(thread.enquiry.extractedSpecs?.matchedProductName) && (
                        <div className="flex justify-between gap-3 border-t border-slate-200 pt-1.5">
                          <span className="text-[#64748B]">Catalog Match</span>
                          <span className="text-right font-medium text-[#1E3A8A]">
                            {String(thread.enquiry.extractedSpecs.matchedProductName)}
                          </span>
                        </div>
                      )}
                    </div>

                    {thread.stepQuote && (
                      <div className="space-y-1.5 rounded-lg border border-orange-200 bg-orange-50 p-3 text-xs text-orange-950">
                        <p className="font-semibold text-orange-900">
                          Staircase Step-Rate Estimate ({thread.stepQuote.totalSteps} steps)
                        </p>
                        <div className="flex justify-between gap-2">
                          <span>Step Cost (@ ₹{formatInr(thread.stepQuote.stepRate)}/step)</span>
                          <span>₹{formatInr(thread.stepQuote.baseStepCost)}</span>
                        </div>
                        <div className="flex justify-between gap-2">
                          <span>Finishing &amp; Wastage</span>
                          <span>₹{formatInr(thread.stepQuote.finishingCost + thread.stepQuote.wastageCost)}</span>
                        </div>
                        <div className="flex justify-between gap-2">
                          <span>Transport &amp; Install</span>
                          <span>₹{formatInr(thread.stepQuote.transportCost + thread.stepQuote.installationCost)}</span>
                        </div>
                        <div className="flex justify-between gap-2">
                          <span>GST ({thread.stepQuote.gstRatePercent}%)</span>
                          <span>₹{formatInr(thread.stepQuote.gstAmount)}</span>
                        </div>
                        <div className="flex justify-between gap-2 border-t border-orange-300 pt-1.5 text-sm font-bold text-orange-950">
                          <span>Total Estimate</span>
                          <span>₹{formatInr(thread.stepQuote.totalAmount)}</span>
                        </div>
                      </div>
                    )}

                    {thread.estimatedQuote && !thread.stepQuote && (
                      <div className="space-y-1.5 rounded-lg border border-[#BFDBFE] bg-[#EFF6FF] p-3 text-xs">
                        <p className="font-semibold text-[#1E3A8A]">
                          Cost Estimate ({thread.estimatedQuote.appliedCalculationMode === "MATERIAL_BASED"
                            ? `${thread.estimatedQuote.estimatedWeightKg} kg`
                            : `${thread.estimatedQuote.totalAreaSqft} sq.ft.`})
                        </p>
                        <div className="flex justify-between gap-2">
                          <span>Fabrication &amp; Material</span>
                          <span>₹{formatInr(thread.estimatedQuote.materialAndFabricationCost)}</span>
                        </div>
                        <div className="flex justify-between gap-2">
                          <span>Finishing &amp; Wastage</span>
                          <span>
                            ₹{formatInr(thread.estimatedQuote.finishingCost + thread.estimatedQuote.wastageCost)}
                          </span>
                        </div>
                        <div className="flex justify-between gap-2">
                          <span>Transport &amp; Installation</span>
                          <span>
                            ₹{formatInr(thread.estimatedQuote.transportCost + thread.estimatedQuote.installationCost)}
                          </span>
                        </div>
                        <div className="flex justify-between gap-2">
                          <span>GST ({thread.estimatedQuote.gstRatePercent}%)</span>
                          <span>₹{formatInr(thread.estimatedQuote.gstAmount)}</span>
                        </div>
                        <div className="flex justify-between gap-2 border-t border-[#93C5FD] pt-1.5 text-sm font-bold text-[#1E3A8A]">
                          <span>Total Estimate</span>
                          <span>₹{formatInr(thread.estimatedQuote.totalAmount)}</span>
                        </div>
                        <div className="mt-2 grid grid-cols-2 gap-1.5 border-t border-[#BFDBFE] pt-2 text-[11px] text-blue-950">
                          <div>
                            <p className="text-[10px] text-blue-700">Sq.ft. Total</p>
                            <p className="font-bold">₹{formatInr(thread.estimatedQuote.dualComparisonTotalArea)}</p>
                          </div>
                          <div>
                            <p className="text-[10px] text-blue-700">Kg Weight Total</p>
                            <p className="font-bold">₹{formatInr(thread.estimatedQuote.dualComparisonTotalWeight)}</p>
                          </div>
                        </div>
                      </div>
                    )}

                    {thread.missingFields.length > 0 ? (
                      <div className="space-y-1.5 rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-950">
                        <p className="font-semibold">Still needed to finalize quote:</p>
                        <div className="flex flex-wrap gap-1">
                          {thread.missingFields.map((field) => (
                            <span
                              key={field}
                              className="rounded-full border border-amber-300 bg-white px-2 py-0.5 text-[10px] font-medium"
                            >
                              {field}
                            </span>
                          ))}
                        </div>
                      </div>
                    ) : (
                      <div className="space-y-2">
                        <div className="flex items-center gap-2 text-xs text-[#15803D]">
                          <CheckCircle2 className="h-4 w-4 shrink-0" />
                          <span>Ready for manager review &amp; formal quotation!</span>
                        </div>
                        {isStaff && (
                          <Button size="sm" className="w-full" asChild>
                            <Link to="/quotations">Open Quotations Workspace</Link>
                          </Button>
                        )}
                      </div>
                    )}
                  </>
                )}
              </CardContent>
            </Card>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <Card className="border-white/15 bg-white/95 shadow-2xl backdrop-blur-md">
              <CardHeader>
                <CardTitle className="text-lg">Deterministic Steel Quote Calculator</CardTitle>
                <CardDescription>Compute exact area, finishing, installation, transport, and 18% GST.</CardDescription>
              </CardHeader>
              <CardContent>
                <form onSubmit={handleCalculate} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div className="space-y-1.5 sm:col-span-2">
                    <Label htmlFor="calcWorkCat">Work Category &amp; Billing Basis</Label>
                    <select
                      id="calcWorkCat"
                      value={workCategory}
                      onChange={(e) =>
                        handleSelectWorkCategory(
                          e.target.value as "GENERAL" | "GRILL" | "STAIRCASE" | "COMPOUND_GATE" | "TRUSS_WORK"
                        )
                      }
                      className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                    >
                      <option value="GENERAL">General Fabrication (Sq.ft. + Kg)</option>
                      <option value="GRILL">Grill → Kg (Weight-Based)</option>
                      <option value="STAIRCASE">Staircase → Step Rate</option>
                      <option value="COMPOUND_GATE">Compound Gate → Sq.ft. + Kg</option>
                      <option value="TRUSS_WORK">Truss Work → Sq.ft. Rate + Kg</option>
                    </select>
                  </div>
                  {workCategory === "STAIRCASE" && (
                    <>
                      <div className="space-y-1.5">
                        <Label htmlFor="calcSteps">Number of Steps</Label>
                        <Input
                          id="calcSteps"
                          type="number"
                          min="1"
                          value={stairSteps}
                          onChange={(e) => setStairSteps(e.target.value)}
                          required
                        />
                      </div>
                      <div className="space-y-1.5">
                        <Label htmlFor="calcStepRate">Rate per Step (₹)</Label>
                        <Input
                          id="calcStepRate"
                          type="number"
                          min="1"
                          value={stepRateInr}
                          onChange={(e) => setStepRateInr(e.target.value)}
                          required
                        />
                      </div>
                    </>
                  )}
                  <div className="space-y-1.5">
                    <Label htmlFor="calcW">Width (ft)</Label>
                    <Input id="calcW" type="number" step="0.1" value={widthFt} onChange={(e) => setWidthFt(e.target.value)} required />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="calcH">Height (ft)</Label>
                    <Input id="calcH" type="number" step="0.1" value={heightFt} onChange={(e) => setHeightFt(e.target.value)} required />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="calcQty">Quantity</Label>
                    <Input id="calcQty" type="number" min="1" value={quantity} onChange={(e) => setQuantity(e.target.value)} required />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="calcDist">Delivery Distance (km)</Label>
                    <Input id="calcDist" type="number" min="0" value={distanceKm} onChange={(e) => setDistanceKm(e.target.value)} required />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="calcMat">Material</Label>
                    <select
                      id="calcMat"
                      value={materialPreference}
                      onChange={(e) => setMaterialPreference(e.target.value)}
                      className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                    >
                      <option value="Mild Steel (MS)">Mild Steel (MS)</option>
                      <option value="SS 304 Stainless Steel">SS 304 Stainless Steel</option>
                    </select>
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="calcFin">Finish</Label>
                    <select
                      id="calcFin"
                      value={finishType}
                      onChange={(e) => setFinishType(e.target.value)}
                      className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                    >
                      <option value="Powder Coating">Powder Coating</option>
                      <option value="Red Oxide Primer">Red Oxide Primer</option>
                      <option value="Mirror Polish">Mirror Polish</option>
                    </select>
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="calcMode">Pricing Mode (Both Supported)</Label>
                    <select
                      id="calcMode"
                      value={calculationMode}
                      onChange={(e) => setCalculationMode(e.target.value as "BOTH" | "AREA_BASED" | "MATERIAL_BASED")}
                      className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                    >
                      <option value="BOTH">Both (Sq.ft. + KG Comparison)</option>
                      <option value="AREA_BASED">Sq.ft. / Area Based</option>
                      <option value="MATERIAL_BASED">KG / Weight Based</option>
                    </select>
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="calcWeight">Est. Weight Kg (optional)</Label>
                    <Input
                      id="calcWeight"
                      type="number"
                      step="0.5"
                      value={estimatedWeightKg}
                      onChange={(e) => setEstimatedWeightKg(e.target.value)}
                      placeholder="Auto from dimensions"
                    />
                  </div>
                  <div className="flex items-center gap-2 sm:col-span-2">
                    <input
                      id="calcInst"
                      type="checkbox"
                      checked={installationRequired}
                      onChange={(e) => setInstallationRequired(e.target.checked)}
                    />
                    <Label htmlFor="calcInst">Include On-Site Installation</Label>
                  </div>
                  <div className="sm:col-span-2">
                    <Button type="submit" disabled={calcLoading} className="w-full">
                      {calcLoading ? "Calculating..." : "Calculate Deterministic Estimate"}
                    </Button>
                  </div>
                </form>
              </CardContent>
            </Card>

            <Card className="border-white/15 bg-white/95 shadow-2xl backdrop-blur-md">
              <CardHeader>
                <CardTitle className="text-lg">Cost Breakdown</CardTitle>
              </CardHeader>
              <CardContent>
                {!calcResult ? (
                  <p className="text-sm text-[#64748B]">
                    Enter dimensions and click Calculate to view itemized fabrication pricing.
                  </p>
                ) : (
                  <div className="space-y-2.5 text-sm">
                    <div className="flex justify-between">
                      <span className="text-[#64748B]">Total Area</span>
                      <span className="font-medium">{calcResult.totalAreaSqft} sq.ft</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-[#64748B]">Base Rate</span>
                      <span className="font-medium">₹{calcResult.areaRatePerSqft} / sq.ft</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-[#64748B]">Material &amp; Fabrication</span>
                      <span>₹{calcResult.materialAndFabricationCost}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-[#64748B]">Finishing</span>
                      <span>₹{calcResult.finishingCost}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-[#64748B]">Installation</span>
                      <span>₹{calcResult.installationCost}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-[#64748B]">Wastage</span>
                      <span>₹{calcResult.wastageCost}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-[#64748B]">Transport</span>
                      <span>₹{calcResult.transportCost}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-[#64748B]">GST ({calcResult.gstRatePercent}%)</span>
                      <span>₹{calcResult.gstAmount}</span>
                    </div>
                    <div className="flex justify-between border-t border-[#E2E8F0] pt-2 text-base font-bold text-[#0F172A]">
                      <span>Estimated Total ({calcResult.appliedCalculationMode})</span>
                      <span>₹{calcResult.totalAmount}</span>
                    </div>
                    {workCategory === "STAIRCASE" && (
                      <div className="rounded-lg border border-orange-200 bg-orange-50 p-3 text-xs text-orange-950 space-y-1">
                        <div className="flex justify-between font-semibold">
                          <span>Staircase Step-Rate Estimate ({Number(stairSteps) || 0} steps × ₹{Number(stepRateInr) || 0})</span>
                          <span>
                            ₹{((Number(stairSteps) || 0) * (Number(stepRateInr) || 0) * (Number(quantity) || 1)).toLocaleString("en-IN")}
                          </span>
                        </div>
                        <div className="flex justify-between text-orange-900">
                          <span>With 18% GST (+ Finishing / Transport)</span>
                          <strong>
                            ₹
                            {Math.round(
                              (((Number(stairSteps) || 0) * (Number(stepRateInr) || 0) * (Number(quantity) || 1)) +
                                calcResult.finishingCost +
                                calcResult.transportCost) *
                                (1 + calcResult.gstRatePercent / 100)
                            ).toLocaleString("en-IN")}
                          </strong>
                        </div>
                      </div>
                    )}
                    <div className="grid grid-cols-1 gap-2 rounded-lg border border-blue-200 bg-blue-50 p-2.5 text-xs text-blue-950 sm:grid-cols-2">
                      <div>
                        <p className="text-[11px] text-blue-700">Sq.ft. Mode Total</p>
                        <p className="font-bold">₹{calcResult.dualComparisonTotalArea}</p>
                        <p className="text-[10px]">{calcResult.totalAreaSqft} sq.ft. @ ₹{calcResult.areaRatePerSqft}</p>
                      </div>
                      <div>
                        <p className="text-[11px] text-blue-700">KG Weight Mode Total</p>
                        <p className="font-bold">₹{calcResult.dualComparisonTotalWeight}</p>
                        <p className="text-[10px]">{calcResult.estimatedWeightKg} kg @ ₹{calcResult.ratePerKg}/kg</p>
                      </div>
                    </div>
                  </div>
                )}
              </CardContent>
            </Card>
          </div>
        )}
      </div>
    </div>
  );
}
