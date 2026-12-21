import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Calculator, IndianRupee, Plus, Scale, Truck, Wrench } from "lucide-react";
import { productsApi } from "@shared/api/phase3Api";
import { phase4Api, type QuoteCalculationResult } from "@shared/api/phase4Api";
import { CategoryPricingBasisGrid } from "@shared/components/common/CategoryPricingBasis";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";

export function PricingAdminPage() {
  const queryClient = useQueryClient();

  const overviewQuery = useQuery({
    queryKey: ["pricing-overview"],
    queryFn: () => phase4Api.getPricingOverview(),
  });
  const categoriesQuery = useQuery({
    queryKey: ["pricing-categories"],
    queryFn: () => productsApi.listCategories(),
  });
  const productsQuery = useQuery({
    queryKey: ["pricing-products"],
    queryFn: () => productsApi.list({ page: 0, size: 60 }),
  });

  // Pricing Rule state
  const [ruleCode, setRuleCode] = useState("");
  const [ruleName, setRuleName] = useState("");
  const [ruleCatId, setRuleCatId] = useState("");
  const [ruleMethod, setRuleMethod] = useState<"AREA_BASED" | "MATERIAL_BASED" | "CUSTOM_OVERRIDE">("AREA_BASED");
  const [areaRate, setAreaRate] = useState("420");
  const [wastagePct, setWastagePct] = useState("6");
  const [gstPct, setGstPct] = useState("18");

  // Labour Rate state
  const [labCode, setLabCode] = useState("");
  const [labOp, setLabOp] = useState("");
  const [labDesc, setLabDesc] = useState("");
  const [labUnit, setLabUnit] = useState("SQFT");
  const [labAmount, setLabAmount] = useState("95");

  // Finishing Rate state
  const [finCode, setFinCode] = useState("");
  const [finType, setFinType] = useState("");
  const [finUnit, setFinUnit] = useState("SQFT");
  const [finAmount, setFinAmount] = useState("55");

  // Transport Rate state
  const [trCode, setTrCode] = useState("");
  const [trVehicle, setTrVehicle] = useState("");
  const [trMinKg, setTrMinKg] = useState("0");
  const [trMaxKg, setTrMaxKg] = useState("2500");
  const [trPerKm, setTrPerKm] = useState("0.22");
  const [trMinCharge, setTrMinCharge] = useState("700");

  // Dual Calculator state
  const [simProductId, setSimProductId] = useState("");
  const [widthFt, setWidthFt] = useState("12");
  const [heightFt, setHeightFt] = useState("6");
  const [qty, setQty] = useState("1");
  const [weightKg, setWeightKg] = useState("");
  const [matPref, setMatPref] = useState("Mild Steel (MS)");
  const [finPref, setFinPref] = useState("Powder Coating");
  const [calcMode, setCalcMode] = useState<"BOTH" | "AREA_BASED" | "MATERIAL_BASED">("BOTH");
  const [distKm, setDistKm] = useState("18");
  const [installReq, setInstallReq] = useState(true);
  const [simResult, setSimResult] = useState<QuoteCalculationResult | null>(null);

  const createRuleMut = useMutation({
    mutationFn: () =>
      phase4Api.createPricingRule({
        ruleCode,
        ruleName,
        productCategoryId: ruleCatId || undefined,
        pricingMethod: ruleMethod,
        areaRatePerSqft: Number(areaRate),
        wastagePercent: Number(wastagePct),
        gstRatePercent: Number(gstPct),
      }),
    onSuccess: () => {
      setRuleCode("");
      setRuleName("");
      void queryClient.invalidateQueries({ queryKey: ["pricing-overview"] });
    },
  });

  const createLabMut = useMutation({
    mutationFn: () =>
      phase4Api.createLabourRate({
        rateCode: labCode,
        operationType: labOp,
        description: labDesc || labOp,
        rateUnit: labUnit,
        rateAmount: Number(labAmount),
      }),
    onSuccess: () => {
      setLabCode("");
      setLabOp("");
      setLabDesc("");
      void queryClient.invalidateQueries({ queryKey: ["pricing-overview"] });
    },
  });

  const createFinMut = useMutation({
    mutationFn: () =>
      phase4Api.createFinishingRate({
        rateCode: finCode,
        finishType: finType,
        rateUnit: finUnit,
        rateAmount: Number(finAmount),
      }),
    onSuccess: () => {
      setFinCode("");
      setFinType("");
      void queryClient.invalidateQueries({ queryKey: ["pricing-overview"] });
    },
  });

  const createTrMut = useMutation({
    mutationFn: () =>
      phase4Api.createTransportRate({
        rateCode: trCode,
        vehicleType: trVehicle,
        minWeightKg: Number(trMinKg),
        maxWeightKg: Number(trMaxKg),
        ratePerKgPerKm: Number(trPerKm),
        minimumCharge: Number(trMinCharge),
      }),
    onSuccess: () => {
      setTrCode("");
      setTrVehicle("");
      void queryClient.invalidateQueries({ queryKey: ["pricing-overview"] });
    },
  });

  const simMut = useMutation({
    mutationFn: () =>
      phase4Api.calculateQuote({
        productId: simProductId || undefined,
        widthFt: Number(widthFt),
        heightFt: Number(heightFt),
        quantity: Number(qty),
        materialPreference: matPref,
        finishType: finPref,
        installationRequired: installReq,
        distanceKm: Number(distKm),
        calculationMode: calcMode,
        estimatedWeightKg: weightKg.trim() ? Number(weightKg) : undefined,
      }),
    onSuccess: (res) => setSimResult(res),
  });

  const data = overviewQuery.data;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Pricing Engine & Dual-Unit Simulator"
        description="Configure KG & Sq.ft. fabrication rules, labour, finishing, transport slabs, and simulate dual totals."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Pricing Rules" },
        ]}
      />

      <Card className="border-[#E2E8F0] bg-[#F8FAFC]">
        <CardHeader className="pb-3">
          <CardTitle className="text-base">Standard Billing Modes by Category</CardTitle>
          <CardDescription>
            Standard workshop pricing units: Grill (Kg), Staircase (Step Rate), Compound Gate (Sq.ft. + Kg), Truss Work (Sq.ft. Rate + Kg).
          </CardDescription>
        </CardHeader>
        <CardContent>
          <CategoryPricingBasisGrid />
        </CardContent>
      </Card>

      {/* Interactive Dual Simulator */}
      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Calculator className="h-4 w-4 text-[#F97316]" />
            Dual Pricing Mode Simulator (KG + Sq.ft. / Piece Comparison)
          </CardTitle>
          <CardDescription>
            Compare area-based Sq.ft. totals alongside KG weight-based pricing using active rules and product rates.
          </CardDescription>
        </CardHeader>
        <CardContent className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
            <div className="col-span-2 sm:col-span-3 space-y-1">
              <Label>Catalog Product (Optional)</Label>
              <select
                value={simProductId}
                onChange={(e) => setSimProductId(e.target.value)}
                className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
              >
                <option value="">General Custom Fabrication</option>
                {(productsQuery.data?.items ?? []).map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.sku} — {p.name} (₹{p.pricePerKg ?? 0}/Kg | ₹{p.pricePerSqft ?? 0}/Sqft)
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <Label>Width (ft)</Label>
              <Input type="number" step="0.1" value={widthFt} onChange={(e) => setWidthFt(e.target.value)} />
            </div>
            <div className="space-y-1">
              <Label>Height (ft)</Label>
              <Input type="number" step="0.1" value={heightFt} onChange={(e) => setHeightFt(e.target.value)} />
            </div>
            <div className="space-y-1">
              <Label>Quantity</Label>
              <Input type="number" min="1" value={qty} onChange={(e) => setQty(e.target.value)} />
            </div>
            <div className="space-y-1">
              <Label>Weight Kg (opt)</Label>
              <Input type="number" step="1" value={weightKg} onChange={(e) => setWeightKg(e.target.value)} placeholder="Auto" />
            </div>
            <div className="space-y-1">
              <Label>Distance (km)</Label>
              <Input type="number" value={distKm} onChange={(e) => setDistKm(e.target.value)} />
            </div>
            <div className="space-y-1">
              <Label>Mode</Label>
              <select
                value={calcMode}
                onChange={(e) => setCalcMode(e.target.value as "BOTH" | "AREA_BASED" | "MATERIAL_BASED")}
                className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
              >
                <option value="BOTH">Both (Sq.ft. + KG)</option>
                <option value="AREA_BASED">Area (Sq.ft.)</option>
                <option value="MATERIAL_BASED">Weight (KG)</option>
              </select>
            </div>
            <div className="space-y-1">
              <Label>Material</Label>
              <select
                value={matPref}
                onChange={(e) => setMatPref(e.target.value)}
                className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
              >
                <option value="Mild Steel (MS)">Mild Steel (MS)</option>
                <option value="SS 304 Stainless Steel">SS 304 Stainless Steel</option>
              </select>
            </div>
            <div className="space-y-1">
              <Label>Finish</Label>
              <select
                value={finPref}
                onChange={(e) => setFinPref(e.target.value)}
                className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
              >
                <option value="Powder Coating">Powder Coating</option>
                <option value="Red Oxide Primer">Red Oxide Primer</option>
                <option value="Mirror Polish">Mirror Polish</option>
              </select>
            </div>
            <div className="flex items-end gap-2">
              <label className="flex items-center gap-2 text-xs text-[#334155] pb-2">
                <input type="checkbox" checked={installReq} onChange={(e) => setInstallReq(e.target.checked)} />
                Installation
              </label>
            </div>
            <div className="col-span-2 sm:col-span-3">
              <Button onClick={() => simMut.mutate()} disabled={simMut.isPending}>
                <Scale className="mr-1.5 h-4 w-4" />
                {simMut.isPending ? "Calculating..." : "Compute Dual Quote"}
              </Button>
            </div>
          </div>

          <div className="rounded-lg border border-[#E2E8F0] bg-[#F8FAFC] p-4 text-xs space-y-2">
            {!simResult ? (
              <p className="text-[#64748B]">Run the simulator to view KG vs Sq.ft. itemized fabrication breakdown.</p>
            ) : (
              <>
                <div className="flex justify-between font-semibold text-[#0F172A]">
                  <span>Applied Mode: {simResult.appliedCalculationMode}</span>
                  <span>{simResult.totalAreaSqft} sq.ft. • {simResult.estimatedWeightKg} kg</span>
                </div>
                <div className="grid grid-cols-2 gap-3 pt-1">
                  <div className="rounded border border-orange-200 bg-orange-50 p-2.5">
                    <p className="text-[11px] text-orange-800">Sq.ft. Mode Total</p>
                    <p className="text-base font-bold text-orange-950">₹{simResult.dualComparisonTotalArea}</p>
                    <p className="text-[10px] text-orange-700">Rate ₹{simResult.areaRatePerSqft}/sq.ft.</p>
                  </div>
                  <div className="rounded border border-blue-200 bg-blue-50 p-2.5">
                    <p className="text-[11px] text-blue-800">KG Mode Total</p>
                    <p className="text-base font-bold text-blue-950">₹{simResult.dualComparisonTotalWeight}</p>
                    <p className="text-[10px] text-blue-700">Rate ₹{simResult.ratePerKg}/kg</p>
                  </div>
                </div>
                <div className="flex justify-between"><span>Fabrication/Material</span><span>₹{simResult.materialAndFabricationCost}</span></div>
                <div className="flex justify-between"><span>Finishing &amp; Wastage</span><span>₹{(simResult.finishingCost + simResult.wastageCost).toFixed(2)}</span></div>
                <div className="flex justify-between"><span>Installation &amp; Transport</span><span>₹{(simResult.installationCost + simResult.transportCost).toFixed(2)}</span></div>
                <div className="flex justify-between"><span>GST ({simResult.gstRatePercent}%)</span><span>₹{simResult.gstAmount}</span></div>
                <div className="flex justify-between border-t border-slate-200 pt-2 text-sm font-bold text-[#0F172A]">
                  <span>Recommended Total</span>
                  <span>₹{simResult.totalAmount}</span>
                </div>
              </>
            )}
          </div>
        </CardContent>
      </Card>

      {/* Rules & Rates Tables + Forms */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-base">
              <IndianRupee className="h-4 w-4 text-[#2563EB]" />
              Category Pricing Rules ({data?.rules.length ?? 0})
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="divide-y divide-[#E2E8F0] text-xs">
              {(data?.rules ?? []).map((r) => (
                <div key={r.id} className="flex items-center justify-between py-2">
                  <div>
                    <p className="font-medium text-[#0F172A]">{r.ruleName}</p>
                    <p className="text-[#64748B]">
                      {r.ruleCode} • {r.pricingMethod} • Wastage {r.wastagePercent}% • GST {r.gstRatePercent}%
                    </p>
                  </div>
                  <Badge variant="default">₹{r.areaRatePerSqft}/sq.ft.</Badge>
                </div>
              ))}
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createRuleMut.mutate();
              }}
              className="grid grid-cols-2 gap-2 border-t border-[#E2E8F0] pt-3"
            >
              <Input placeholder="Rule Code" value={ruleCode} onChange={(e) => setRuleCode(e.target.value)} required />
              <Input placeholder="Rule Name" value={ruleName} onChange={(e) => setRuleName(e.target.value)} required />
              <select
                value={ruleCatId}
                onChange={(e) => setRuleCatId(e.target.value)}
                className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
              >
                <option value="">All Categories</option>
                {(categoriesQuery.data ?? []).map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
              <select
                value={ruleMethod}
                onChange={(e) => setRuleMethod(e.target.value as "AREA_BASED" | "MATERIAL_BASED" | "CUSTOM_OVERRIDE")}
                className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
              >
                <option value="AREA_BASED">Area (Sq.ft.)</option>
                <option value="MATERIAL_BASED">Weight (Kg)</option>
                <option value="CUSTOM_OVERRIDE">Custom Override</option>
              </select>
              <Input type="number" placeholder="Area Rate" value={areaRate} onChange={(e) => setAreaRate(e.target.value)} required />
              <div className="flex gap-2">
                <Input type="number" placeholder="Wastage %" value={wastagePct} onChange={(e) => setWastagePct(e.target.value)} />
                <Input type="number" placeholder="GST %" value={gstPct} onChange={(e) => setGstPct(e.target.value)} />
              </div>
              <Button size="sm" className="col-span-2" disabled={createRuleMut.isPending}>
                <Plus className="mr-1 h-3.5 w-3.5" /> Add Pricing Rule
              </Button>
            </form>
          </CardContent>
        </Card>

        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-base">
              <Wrench className="h-4 w-4 text-[#F97316]" />
              Labour &amp; Finishing Rates
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="space-y-1 text-xs">
              <p className="font-semibold text-[#334155]">Labour Rates ({data?.labourRates.length ?? 0})</p>
              {(data?.labourRates ?? []).map((l) => (
                <div key={l.id} className="flex justify-between rounded bg-slate-50 px-2.5 py-1.5">
                  <span>{l.operationType} ({l.rateCode})</span>
                  <strong>₹{l.rateAmount} / {l.rateUnit}</strong>
                </div>
              ))}
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createLabMut.mutate();
              }}
              className="grid grid-cols-2 gap-2 sm:grid-cols-4"
            >
              <Input placeholder="Code" value={labCode} onChange={(e) => setLabCode(e.target.value)} required />
              <Input placeholder="Operation" value={labOp} onChange={(e) => setLabOp(e.target.value)} required />
              <Input placeholder="Unit" value={labUnit} onChange={(e) => setLabUnit(e.target.value)} required />
              <Input type="number" placeholder="₹ Rate" value={labAmount} onChange={(e) => setLabAmount(e.target.value)} required />
              <Button size="sm" variant="outline" className="col-span-2 sm:col-span-4" disabled={createLabMut.isPending}>
                Add Labour Rate
              </Button>
            </form>

            <div className="space-y-1 border-t border-[#E2E8F0] pt-3 text-xs">
              <p className="font-semibold text-[#334155]">Finishing Rates ({data?.finishingRates.length ?? 0})</p>
              {(data?.finishingRates ?? []).map((f) => (
                <div key={f.id} className="flex justify-between rounded bg-slate-50 px-2.5 py-1.5">
                  <span>{f.finishType} ({f.rateCode})</span>
                  <strong>₹{f.rateAmount} / {f.rateUnit}</strong>
                </div>
              ))}
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createFinMut.mutate();
              }}
              className="grid grid-cols-2 gap-2 sm:grid-cols-4"
            >
              <Input placeholder="Code" value={finCode} onChange={(e) => setFinCode(e.target.value)} required />
              <Input placeholder="Finish" value={finType} onChange={(e) => setFinType(e.target.value)} required />
              <Input placeholder="Unit" value={finUnit} onChange={(e) => setFinUnit(e.target.value)} required />
              <Input type="number" placeholder="₹ Rate" value={finAmount} onChange={(e) => setFinAmount(e.target.value)} required />
              <Button size="sm" variant="outline" className="col-span-2 sm:col-span-4" disabled={createFinMut.isPending}>
                Add Finishing Rate
              </Button>
            </form>
          </CardContent>
        </Card>
      </div>

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Truck className="h-4 w-4 text-[#0F766E]" />
            Transport &amp; Logistics Rate Slabs ({data?.transportRates.length ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {(data?.transportRates ?? []).map((t) => (
              <div key={t.id} className="rounded-lg border border-[#E2E8F0] p-3 text-xs">
                <div className="flex items-center justify-between">
                  <span className="font-semibold text-[#0F172A]">{t.vehicleType}</span>
                  <Badge variant="neutral">{t.rateCode}</Badge>
                </div>
                <p className="mt-1 text-[#64748B]">
                  {t.minWeightKg}–{t.maxWeightKg} kg • ₹{t.ratePerKgPerKm}/kg/km • Min ₹{t.minimumCharge}
                </p>
              </div>
            ))}
          </div>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              createTrMut.mutate();
            }}
            className="grid grid-cols-2 gap-2 border-t border-[#E2E8F0] pt-3 sm:grid-cols-6"
          >
            <Input placeholder="Code" value={trCode} onChange={(e) => setTrCode(e.target.value)} required />
            <Input placeholder="Vehicle" value={trVehicle} onChange={(e) => setTrVehicle(e.target.value)} required />
            <Input type="number" placeholder="Min Kg" value={trMinKg} onChange={(e) => setTrMinKg(e.target.value)} required />
            <Input type="number" placeholder="Max Kg" value={trMaxKg} onChange={(e) => setTrMaxKg(e.target.value)} required />
            <Input type="number" step="0.01" placeholder="₹/kg/km" value={trPerKm} onChange={(e) => setTrPerKm(e.target.value)} required />
            <Input type="number" placeholder="Min ₹" value={trMinCharge} onChange={(e) => setTrMinCharge(e.target.value)} required />
            <Button size="sm" className="col-span-2 sm:col-span-6" disabled={createTrMut.isPending}>
              Add Transport Slab
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
