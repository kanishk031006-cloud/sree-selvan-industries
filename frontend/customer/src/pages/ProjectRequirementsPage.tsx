import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import {
  ArrowLeft,
  ArrowRight,
  Bot,
  CheckCircle2,
  Loader2,
  MapPin,
  Ruler,
  Send,
} from "lucide-react";
import { phase4Api, type AiEnquiryThread } from "@shared/api/phase4Api";
import {
  CATEGORY_PRICING_BASIS,
  type CategoryPricingBasisItem,
} from "@shared/components/common/CategoryPricingBasis";
import { PriceDisclaimer } from "@shared/components/common/PriceDisclaimer";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import { Textarea } from "@shared/components/ui/textarea";
import { useAuth } from "@shared/contexts/AuthContext";
import { COMPANY_PROFILE } from "@/data/companyProfile";

interface CategoryConfig {
  typeOptions: string[];
  designLabel: string;
  designOptions: string[];
  sizeFirstLabel: string;
  sizeFirstDefault: string;
  sizeSecondLabel: string;
  sizeSecondDefault: string;
  qtyLabel: string;
  defaultWeightKg: string;
  defaultSteps: string;
  extraNotesPlaceholder: string;
  highlights: string[];
}

const CATEGORY_CONFIG: Record<CategoryPricingBasisItem["key"], CategoryConfig> = {
  GRILL: {
    typeOptions: [
      "Window Safety Grill",
      "Balcony Safety Grill",
      "Staircase Side Grill",
      "Ventilator / Custom Grill",
    ],
    designLabel: "Bar / Pipe Design",
    designOptions: [
      "12 mm Square Rod",
      "16 mm Square Rod",
      "MS Box Pipe Grid",
      "Designer Pattern",
    ],
    sizeFirstLabel: "Width (ft)",
    sizeFirstDefault: "5",
    sizeSecondLabel: "Height (ft)",
    sizeSecondDefault: "4",
    qtyLabel: "Number of Grills",
    defaultWeightKg: "180",
    defaultSteps: "",
    extraNotesPlaceholder:
      "Specify rod spacing, opening/emergency door, colour shade, or floor level...",
    highlights: [
      "Billed fairly by steel weight (Kg)",
      "MS & SS 304 options available",
      "Primer, enamel, or powder coating",
    ],
  },
  STAIRCASE: {
    typeOptions: [
      "Straight C-Channel Stringer Staircase",
      "L-Shape Landing Staircase",
      "Compact Spiral Staircase",
      "Heavy Industrial Access Staircase",
    ],
    designLabel: "Handrail Style",
    designOptions: [
      "MS Flat Bar Handrail",
      "SS 304 Round Pipe Railing",
      "MS Pipe with Vertical Bars",
      "No Handrail (Frame Only)",
    ],
    sizeFirstLabel: "Length / Run (ft)",
    sizeFirstDefault: "14",
    sizeSecondLabel: "Step Width (ft)",
    sizeSecondDefault: "3.5",
    qtyLabel: "Number of Staircases",
    defaultWeightKg: "",
    defaultSteps: "14",
    extraNotesPlaceholder:
      "Mention floor-to-floor height, checkered plate / wooden tread preference, or indoor/outdoor site...",
    highlights: [
      "Transparent per-step fabrication rate",
      "Heavy structural stringer & treads",
      "Custom handrail & on-site welding",
    ],
  },
  COMPOUND_GATE: {
    typeOptions: [
      "MS Swing Entrance Gate",
      "Sliding Compound Gate",
      "Bi-Fold Autogate System",
      "CNC Laser-Cut Designer Gate",
    ],
    designLabel: "Frame / Sheet Gauge",
    designOptions: [
      "Standard 1.6 mm Tube",
      "Medium 2.0 mm Tube",
      "Heavy 2.5 mm Tube",
      "Sheet Inlay + Heavy Frame",
    ],
    sizeFirstLabel: "Gate Width (ft)",
    sizeFirstDefault: "12",
    sizeSecondLabel: "Gate Height (ft)",
    sizeSecondDefault: "6",
    qtyLabel: "Quantity",
    defaultWeightKg: "",
    defaultSteps: "",
    extraNotesPlaceholder:
      "Mention wicket door, automation motor, pillar hooks, lock box, or laser-cut pattern...",
    highlights: [
      "Area (Sq.ft.) + Weight (Kg) comparison",
      "Swing, sliding & designer options",
      "Anti-rust primer or powder coating",
    ],
  },
  TRUSS_WORK: {
    typeOptions: [
      "Residential Roof Truss",
      "Vehicle Parking Canopy",
      "Industrial Workshop Shed",
      "Terrace / Mezzanine Shade",
    ],
    designLabel: "Roofing Sheet Type",
    designOptions: [
      "Colour-Coated GI Sheet (0.5 mm)",
      "Polycarbonate Translucent Sheet",
      "Insulated PUF Panel",
      "Steel Truss Frame Only",
    ],
    sizeFirstLabel: "Span Width (ft)",
    sizeFirstDefault: "30",
    sizeSecondLabel: "Length (ft)",
    sizeSecondDefault: "20",
    qtyLabel: "Number of Bays",
    defaultWeightKg: "",
    defaultSteps: "",
    extraNotesPlaceholder:
      "Mention clear column height, side cladding, gutter/downpipe, or existing wall support...",
    highlights: [
      "Sq.ft. Rate + Weight (Kg) breakdown",
      "Tubular & structural steel spans",
      "Full erection & roofing support",
    ],
  },
};

function formatInr(value: number | string | null | undefined): string {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return "0.00";
  return num.toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });
}

export function ProjectRequirementsPage() {
  const { category } = useParams<{ category: string }>();
  const location = useLocation();
  const navigate = useNavigate();
  const { user } = useAuth();

  const isCustomerPortal = location.pathname.startsWith("/customer/");
  const basePath = isCustomerPortal ? "/customer/project-details" : "/project-details";
  const backPath = isCustomerPortal ? "/customer/products" : "/products";
  const aiQuotePath = isCustomerPortal ? "/customer/ai-quotation" : "/ai-quotation";

  const selectedItem =
    CATEGORY_PRICING_BASIS.find((c) => c.slug === (category ?? "").toLowerCase()) ??
    CATEGORY_PRICING_BASIS[0];
  const cfg = CATEGORY_CONFIG[selectedItem.key];

  // Form fields
  const [workType, setWorkType] = useState(cfg.typeOptions[0]);
  const [designSpec, setDesignSpec] = useState(cfg.designOptions[0]);
  const [material, setMaterial] = useState("Mild Steel (MS)");
  const [finish, setFinish] = useState(
    selectedItem.key === "GRILL" || selectedItem.key === "TRUSS_WORK"
      ? "Red Oxide Primer"
      : "Powder Coating"
  );
  const [widthFt, setWidthFt] = useState(cfg.sizeFirstDefault);
  const [heightFt, setHeightFt] = useState(cfg.sizeSecondDefault);
  const [quantity, setQuantity] = useState("1");
  const [steps, setSteps] = useState(cfg.defaultSteps);
  const [weightKg, setWeightKg] = useState(cfg.defaultWeightKg);
  const [distanceKm, setDistanceKm] = useState("15");
  const [city, setCity] = useState("Erode");
  const [installationRequired, setInstallationRequired] = useState(true);
  const [notes, setNotes] = useState("");
  const [fullName, setFullName] = useState(user?.fullName ?? "");
  const [phone, setPhone] = useState(user?.phone ?? "");

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<{ fullName?: string; phone?: string }>({});
  const [result, setResult] = useState<AiEnquiryThread | null>(null);

  // Reset category-specific defaults when switching between Grill / Staircase / Gate / Truss
  useEffect(() => {
    const nextCfg = CATEGORY_CONFIG[selectedItem.key];
    setWorkType(nextCfg.typeOptions[0]);
    setDesignSpec(nextCfg.designOptions[0]);
    setFinish(
      selectedItem.key === "GRILL" || selectedItem.key === "TRUSS_WORK"
        ? "Red Oxide Primer"
        : "Powder Coating"
    );
    setWidthFt(nextCfg.sizeFirstDefault);
    setHeightFt(nextCfg.sizeSecondDefault);
    setQuantity("1");
    setSteps(nextCfg.defaultSteps);
    setWeightKg(nextCfg.defaultWeightKg);
    setResult(null);
    setError(null);
  }, [selectedItem.key]);

  useEffect(() => {
    if (user) {
      setFullName((prev) => prev || user.fullName);
      setPhone((prev) => prev || user.phone);
    }
  }, [user]);

  const buildSummaryMessage = (): string => {
    const parts: string[] = [
      `Need ${quantity || "1"} ${workType} (${selectedItem.category}, ${selectedItem.unitLabel})`,
    ];
    if (widthFt.trim() && heightFt.trim()) {
      parts.push(`size ${widthFt.trim()}x${heightFt.trim()} ft`);
    }
    if (selectedItem.key === "STAIRCASE" && steps.trim()) {
      parts.push(`${steps.trim()} steps`);
    }
    if (weightKg.trim()) {
      parts.push(`approx ${weightKg.trim()} kg`);
    }
    parts.push(`material ${material}`);
    parts.push(`spec: ${designSpec}`);
    parts.push(`finish: ${finish}`);
    parts.push(installationRequired ? "with installation" : "supply only (no installation)");
    if (city.trim()) {
      parts.push(`in ${city.trim()}`);
    }
    if (distanceKm.trim()) {
      parts.push(`${distanceKm.trim()} km transport`);
    }
    if (notes.trim()) {
      parts.push(`Notes: ${notes.trim()}`);
    }
    return parts.join(", ");
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!user) {
      const errs: { fullName?: string; phone?: string } = {};
      if (fullName.trim().length < 2) {
        errs.fullName = "Your name is required";
      }
      if (!/^[0-9+\-\s]{10,15}$/.test(phone.trim())) {
        errs.phone = "Enter a valid 10-digit mobile number";
      }
      setFieldErrors(errs);
      if (Object.keys(errs).length > 0) return;
    }
    setFieldErrors({});
    setSubmitting(true);

    try {
      const thread = await phase4Api.startAiEnquiry({
        fullName: user ? undefined : fullName.trim(),
        phone: user ? undefined : phone.trim(),
        productCategoryName: `${selectedItem.category} (${selectedItem.unitLabel})`,
        materialPreference: material,
        finishingPreference: finish,
        installationRequired,
        deliveryLocationText: city.trim() || undefined,
        message: buildSummaryMessage(),
      });
      setResult(thread);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Unable to submit your project requirements right now. Please try again."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleContinueInAiChat = () => {
    navigate(aiQuotePath, {
      state: { prefillMessage: buildSummaryMessage() },
    });
  };

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-6 sm:space-y-8 sm:py-10">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link
          to={backPath}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-[#2563EB] hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          Back to Product Catalog
        </Link>

        <div className="flex flex-wrap gap-1.5">
          {CATEGORY_PRICING_BASIS.map((item) => (
            <Link
              key={item.key}
              to={`${basePath}/${item.slug}`}
              className={`rounded-full border px-3 py-1.5 text-xs font-semibold transition-colors ${
                item.key === selectedItem.key
                  ? "border-[#F97316] bg-[#F97316] text-white shadow-sm"
                  : "border-slate-200 bg-white text-[#475569] hover:border-[#F97316] hover:text-[#F97316]"
              }`}
            >
              {item.category}
            </Link>
          ))}
        </div>
      </div>

      {/* Category Header Card */}
      <Card className="overflow-hidden border-[#E2E8F0]">
        <div className="grid grid-cols-1 md:grid-cols-12">
          <div className="relative h-52 bg-slate-100 md:col-span-5 md:h-auto">
            <img
              src={selectedItem.image}
              alt={selectedItem.category}
              className="h-full w-full object-cover"
            />
            <div
              className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/55 via-black/10 to-transparent"
              aria-hidden="true"
            />
            <Badge className="absolute left-3 top-3 border border-white/25 bg-[#171717]/80 text-white backdrop-blur-sm">
              Billing: {selectedItem.unitLabel}
            </Badge>
          </div>

          <div className="flex flex-col justify-center space-y-3 p-5 sm:p-6 md:col-span-7">
            <div className="flex flex-wrap items-center gap-2">
              <Badge variant="default">Project Requirements</Badge>
              <Badge variant="neutral">{selectedItem.unitLabel}</Badge>
            </div>
            <h1 className="font-display text-2xl font-extrabold tracking-tight text-[#171717] sm:text-3xl">
              {selectedItem.category} Project Details
            </h1>
            <p className="text-sm leading-relaxed text-[#475569]">
              {selectedItem.summary} Share your measurements, material choice, and site location below to receive an itemized estimate and workshop review.
            </p>
            <ul className="grid grid-cols-1 gap-1.5 pt-1 text-xs text-[#334155] sm:grid-cols-3">
              {cfg.highlights.map((h) => (
                <li key={h} className="flex items-center gap-1.5">
                  <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-[#16A34A]" />
                  <span>{h}</span>
                </li>
              ))}
            </ul>
          </div>
        </div>
      </Card>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Requirements Form */}
        <Card className="border-[#E2E8F0] lg:col-span-2">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-lg">
              <Ruler className="h-5 w-5 text-[#F97316]" />
              Tell Us Your {selectedItem.category} Requirements
            </CardTitle>
            <CardDescription>
              Fill in what you know — our team will verify exact measurements before locking your quotation.
            </CardDescription>
          </CardHeader>
          <CardContent>
            {result ? (
              <div className="space-y-4">
                <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-emerald-950">
                  <div className="flex items-center gap-2 text-base font-bold">
                    <CheckCircle2 className="h-5 w-5 text-[#16A34A]" />
                    Requirements Submitted — {result.enquiry.enquiryNumber}
                  </div>
                  <p className="mt-1 text-xs text-emerald-900">
                    We recorded your {selectedItem.category.toLowerCase()} requirements and calculated an initial estimate. Our team will review and confirm final site pricing.
                  </p>
                </div>

                {result.stepQuote && (
                  <div className="space-y-1.5 rounded-lg border border-orange-200 bg-orange-50 p-4 text-xs text-orange-950">
                    <p className="text-sm font-bold text-orange-900">
                      Estimated Staircase Cost ({result.stepQuote.totalSteps} steps)
                    </p>
                    <div className="flex justify-between gap-2">
                      <span>Base Step Cost (@ ₹{formatInr(result.stepQuote.stepRate)}/step)</span>
                      <span>₹{formatInr(result.stepQuote.baseStepCost)}</span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span>Finishing &amp; Wastage</span>
                      <span>₹{formatInr(result.stepQuote.finishingCost + result.stepQuote.wastageCost)}</span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span>Transport &amp; Installation</span>
                      <span>₹{formatInr(result.stepQuote.transportCost + result.stepQuote.installationCost)}</span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span>GST ({result.stepQuote.gstRatePercent}%)</span>
                      <span>₹{formatInr(result.stepQuote.gstAmount)}</span>
                    </div>
                    <div className="flex justify-between gap-2 border-t border-orange-300 pt-2 text-sm font-bold">
                      <span>Total Estimate</span>
                      <span>₹{formatInr(result.stepQuote.totalAmount)}</span>
                    </div>
                  </div>
                )}

                {result.estimatedQuote && !result.stepQuote && (
                  <div className="space-y-1.5 rounded-lg border border-blue-200 bg-blue-50 p-4 text-xs text-blue-950">
                    <p className="text-sm font-bold text-blue-900">
                      Estimated Cost ({selectedItem.unitLabel})
                    </p>
                    <div className="flex justify-between gap-2">
                      <span>Material &amp; Fabrication</span>
                      <span>₹{formatInr(result.estimatedQuote.materialAndFabricationCost)}</span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span>Finishing &amp; Wastage</span>
                      <span>
                        ₹{formatInr(result.estimatedQuote.finishingCost + result.estimatedQuote.wastageCost)}
                      </span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span>Transport &amp; Installation</span>
                      <span>
                        ₹{formatInr(result.estimatedQuote.transportCost + result.estimatedQuote.installationCost)}
                      </span>
                    </div>
                    <div className="flex justify-between gap-2">
                      <span>GST ({result.estimatedQuote.gstRatePercent}%)</span>
                      <span>₹{formatInr(result.estimatedQuote.gstAmount)}</span>
                    </div>
                    <div className="flex justify-between gap-2 border-t border-blue-300 pt-2 text-sm font-bold">
                      <span>Total Estimate</span>
                      <span>₹{formatInr(result.estimatedQuote.totalAmount)}</span>
                    </div>
                  </div>
                )}

                <div className="flex flex-wrap gap-2.5 pt-1">
                  <Button type="button" onClick={() => setResult(null)} variant="outline">
                    Edit Requirements
                  </Button>
                  <Button type="button" asChild>
                    <Link to={aiQuotePath} state={{ prefillMessage: buildSummaryMessage() }}>
                      <Bot className="mr-1.5 h-4 w-4" />
                      Continue in AI Quotation
                    </Link>
                  </Button>
                </div>
              </div>
            ) : (
              <form onSubmit={handleSubmit} noValidate className="space-y-4">
                {error && (
                  <p
                    role="alert"
                    className="rounded-md border border-[#FECACA] bg-[#FEF2F2] p-3 text-xs text-[#B91C1C]"
                  >
                    {error}
                  </p>
                )}

                {!user && (
                  <div className="grid grid-cols-1 gap-4 rounded-lg border border-slate-200 bg-slate-50/80 p-3.5 sm:grid-cols-2">
                    <div className="space-y-1.5">
                      <Label htmlFor="reqName">Your Name</Label>
                      <Input
                        id="reqName"
                        value={fullName}
                        onChange={(e) => setFullName(e.target.value)}
                        placeholder="e.g. Ramesh Kumar"
                      />
                      {fieldErrors.fullName && (
                        <p className="text-xs text-[#DC2626]">{fieldErrors.fullName}</p>
                      )}
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor="reqPhone">Mobile Number</Label>
                      <Input
                        id="reqPhone"
                        value={phone}
                        onChange={(e) => setPhone(e.target.value)}
                        placeholder="10-digit mobile number"
                      />
                      {fieldErrors.phone && (
                        <p className="text-xs text-[#DC2626]">{fieldErrors.phone}</p>
                      )}
                    </div>
                  </div>
                )}

                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div className="space-y-1.5">
                    <Label htmlFor="reqType">{selectedItem.category} Type</Label>
                    <select
                      id="reqType"
                      value={workType}
                      onChange={(e) => setWorkType(e.target.value)}
                      className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                    >
                      {cfg.typeOptions.map((opt) => (
                        <option key={opt} value={opt}>
                          {opt}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="reqDesign">{cfg.designLabel}</Label>
                    <select
                      id="reqDesign"
                      value={designSpec}
                      onChange={(e) => setDesignSpec(e.target.value)}
                      className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                    >
                      {cfg.designOptions.map((opt) => (
                        <option key={opt} value={opt}>
                          {opt}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="reqMaterial">Material</Label>
                    <select
                      id="reqMaterial"
                      value={material}
                      onChange={(e) => setMaterial(e.target.value)}
                      className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                    >
                      <option value="Mild Steel (MS)">Mild Steel (MS)</option>
                      <option value="SS 304 Stainless Steel">SS 304 Stainless Steel</option>
                      <option value="MS + SS Combination">MS + SS Combination</option>
                    </select>
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="reqFinish">Surface Finish</Label>
                    <select
                      id="reqFinish"
                      value={finish}
                      onChange={(e) => setFinish(e.target.value)}
                      className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                    >
                      <option value="Red Oxide Primer">Red Oxide Primer</option>
                      <option value="Enamel Paint Finish">Enamel Paint Finish</option>
                      <option value="Powder Coating">Powder Coating</option>
                      <option value="Mirror / Brushed Polish">Mirror / Brushed Polish (SS)</option>
                    </select>
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
                  <div className="space-y-1.5">
                    <Label htmlFor="reqWidth">{cfg.sizeFirstLabel}</Label>
                    <Input
                      id="reqWidth"
                      type="number"
                      step="0.1"
                      min="0.5"
                      value={widthFt}
                      onChange={(e) => setWidthFt(e.target.value)}
                    />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="reqHeight">{cfg.sizeSecondLabel}</Label>
                    <Input
                      id="reqHeight"
                      type="number"
                      step="0.1"
                      min="0.5"
                      value={heightFt}
                      onChange={(e) => setHeightFt(e.target.value)}
                    />
                  </div>
                  <div className="col-span-2 space-y-1.5 sm:col-span-1">
                    <Label htmlFor="reqQty">{cfg.qtyLabel}</Label>
                    <Input
                      id="reqQty"
                      type="number"
                      min="1"
                      value={quantity}
                      onChange={(e) => setQuantity(e.target.value)}
                    />
                  </div>

                  {selectedItem.key === "STAIRCASE" && (
                    <div className="space-y-1.5">
                      <Label htmlFor="reqSteps">Number of Steps</Label>
                      <Input
                        id="reqSteps"
                        type="number"
                        min="1"
                        value={steps}
                        onChange={(e) => setSteps(e.target.value)}
                        placeholder="e.g. 14"
                      />
                    </div>
                  )}

                  <div className="space-y-1.5">
                    <Label htmlFor="reqWeight">
                      Est. Weight (Kg){selectedItem.key === "GRILL" ? "" : " (optional)"}
                    </Label>
                    <Input
                      id="reqWeight"
                      type="number"
                      step="1"
                      min="1"
                      value={weightKg}
                      onChange={(e) => setWeightKg(e.target.value)}
                      placeholder="Auto-estimated if blank"
                    />
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="reqDistance">Distance (km)</Label>
                    <Input
                      id="reqDistance"
                      type="number"
                      min="0"
                      value={distanceKm}
                      onChange={(e) => setDistanceKm(e.target.value)}
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div className="space-y-1.5">
                    <Label htmlFor="reqCity">Site City / Area</Label>
                    <div className="relative">
                      <MapPin className="pointer-events-none absolute left-2.5 top-2.5 h-4 w-4 text-[#94A3B8]" />
                      <Input
                        id="reqCity"
                        value={city}
                        onChange={(e) => setCity(e.target.value)}
                        placeholder="e.g. Erode, Perundurai, Bhavani"
                        className="pl-8"
                      />
                    </div>
                  </div>
                  <div className="flex items-end pb-2">
                    <label className="flex cursor-pointer items-center gap-2 text-sm font-medium text-[#171717]">
                      <input
                        type="checkbox"
                        checked={installationRequired}
                        onChange={(e) => setInstallationRequired(e.target.checked)}
                        className="h-4 w-4 rounded accent-[#F97316]"
                      />
                      <span>Include on-site installation</span>
                    </label>
                  </div>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="reqNotes">Additional Requirements &amp; Notes</Label>
                  <Textarea
                    id="reqNotes"
                    rows={3}
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                    placeholder={cfg.extraNotesPlaceholder}
                  />
                </div>

                <div className="flex flex-col gap-2.5 pt-2 sm:flex-row">
                  <Button type="submit" disabled={submitting} className="w-full sm:w-auto">
                    {submitting ? (
                      <Loader2 className="mr-1.5 h-4 w-4 animate-spin" />
                    ) : (
                      <Send className="mr-1.5 h-4 w-4" />
                    )}
                    {submitting
                      ? "Submitting & Estimating..."
                      : "Submit Requirements & Get Quote"}
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    onClick={handleContinueInAiChat}
                    className="w-full sm:w-auto"
                  >
                    <Bot className="mr-1.5 h-4 w-4" />
                    Open in AI Quotation Chat
                  </Button>
                </div>
              </form>
            )}
          </CardContent>
        </Card>

        {/* Side Summary Card */}
        <div className="space-y-4">
          <Card className="border-[#E2E8F0] bg-[#F8FAFC]">
            <CardHeader className="pb-3">
              <CardTitle className="text-base">Requirement Summary</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2 text-xs text-[#334155]">
              <div className="flex justify-between gap-2">
                <span className="text-[#64748B]">Category</span>
                <span className="font-semibold text-[#171717]">{selectedItem.category}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-[#64748B]">Billing Unit</span>
                <span className="font-semibold text-[#F97316]">{selectedItem.unitLabel}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-[#64748B]">Selected Type</span>
                <span className="text-right font-medium">{workType}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-[#64748B]">Material</span>
                <span className="text-right font-medium">{material}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-[#64748B]">Finish</span>
                <span className="text-right font-medium">{finish}</span>
              </div>
              {widthFt && heightFt && (
                <div className="flex justify-between gap-2">
                  <span className="text-[#64748B]">Dimensions</span>
                  <span className="font-medium">
                    {widthFt} × {heightFt} ft (Qty {quantity || 1})
                  </span>
                </div>
              )}
              {selectedItem.key === "STAIRCASE" && steps && (
                <div className="flex justify-between gap-2">
                  <span className="text-[#64748B]">Steps</span>
                  <span className="font-medium">{steps} steps</span>
                </div>
              )}
              {weightKg && (
                <div className="flex justify-between gap-2">
                  <span className="text-[#64748B]">Est. Weight</span>
                  <span className="font-medium">{weightKg} kg</span>
                </div>
              )}
              <div className="flex justify-between gap-2">
                <span className="text-[#64748B]">Installation</span>
                <span className="font-medium">{installationRequired ? "Included" : "Supply Only"}</span>
              </div>
              <div className="flex justify-between gap-2">
                <span className="text-[#64748B]">Location</span>
                <span className="font-medium">{city || "—"}</span>
              </div>
              <div className="border-t border-slate-200 pt-3">
                <Link
                  to={aiQuotePath}
                  state={{ prefillMessage: buildSummaryMessage() }}
                  className="inline-flex items-center gap-1 font-semibold text-[#2563EB] hover:underline"
                >
                  Prefer chatting? Use AI Quotation
                  <ArrowRight className="h-3.5 w-3.5" />
                </Link>
              </div>
            </CardContent>
          </Card>

          <PriceDisclaimer />

          <Card className="border-slate-200 bg-white">
            <CardContent className="space-y-2 p-4 text-xs text-[#475569]">
              <p className="font-display text-sm font-bold text-[#171717]">
                Need Help With Measurements?
              </p>
              <p>
                {COMPANY_PROFILE.name} — {COMPANY_PROFILE.experienceYears} years of
                experience in Grill Works, Helical Staircases, Compound Gates &amp; Truss Works.
              </p>
              <p className="font-semibold text-[#0F172A]">
                <a
                  href={`tel:${COMPANY_PROFILE.contact.phones[0].tel}`}
                  className="hover:text-[#F97316]"
                >
                  {COMPANY_PROFILE.contact.phones[0].display}
                </a>{" "}
                |{" "}
                <a
                  href={`tel:${COMPANY_PROFILE.contact.phones[1].tel}`}
                  className="hover:text-[#F97316]"
                >
                  {COMPANY_PROFILE.contact.phones[1].display}
                </a>
              </p>
              <p>
                <a
                  href={`mailto:${COMPANY_PROFILE.contact.email}`}
                  className="break-all text-[#2563EB] hover:underline"
                >
                  {COMPANY_PROFILE.contact.email}
                </a>
              </p>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
