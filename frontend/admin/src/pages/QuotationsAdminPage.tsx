import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CheckCircle2, FileText, Plus, Send, ShoppingCart, XCircle } from "lucide-react";
import { customersApi } from "@shared/api/phase2Api";
import { productsApi } from "@shared/api/phase3Api";
import { phase4Api } from "@shared/api/phase4Api";
import { ordersApi, quotationsApi } from "@shared/api/erpApi";
import { PriceDisclaimer } from "@shared/components/common/PriceDisclaimer";
import { StatusBadge } from "@shared/components/common/StatusBadge";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";

export function QuotationsAdminPage() {
  const queryClient = useQueryClient();

  const quotesQuery = useQuery({
    queryKey: ["admin-quotations"],
    queryFn: () => quotationsApi.list(),
  });
  const customersQuery = useQuery({
    queryKey: ["admin-quote-customers"],
    queryFn: () => customersApi.list({ page: 0, size: 50 }),
  });
  const productsQuery = useQuery({
    queryKey: ["admin-quote-products"],
    queryFn: () => productsApi.list({ page: 0, size: 60 }),
  });
  const enquiriesQuery = useQuery({
    queryKey: ["admin-quote-enquiries"],
    queryFn: () => phase4Api.listEnquiries(0, 20),
  });

  const [customerId, setCustomerId] = useState("");
  const [enquiryId, setEnquiryId] = useState("");
  const [productId, setProductId] = useState("");
  const [itemName, setItemName] = useState("MS Heavy Sliding Main Gate");
  const [pricingMethod, setPricingMethod] = useState<"AREA_BASED" | "MATERIAL_BASED">("AREA_BASED");
  const [widthFt, setWidthFt] = useState("14");
  const [heightFt, setHeightFt] = useState("6.5");
  const [quantity, setQuantity] = useState("1");
  const [estimatedWeightKg, setEstimatedWeightKg] = useState("240");
  const [materialPreference, setMaterialPreference] = useState("Mild Steel");
  const [finishSpec, setFinishSpec] = useState("Powder Coating");
  const [distanceKm, setDistanceKm] = useState("15");
  const [installationRequired, setInstallationRequired] = useState(true);
  const [submitImmediately, setSubmitImmediately] = useState(true);
  const [feedbackMsg, setFeedbackMsg] = useState<string | null>(null);

  const createQuoteMut = useMutation({
    mutationFn: () =>
      quotationsApi.create({
        customerId: customerId || undefined,
        enquiryId: enquiryId || undefined,
        distanceKm: Number(distanceKm),
        submitForApproval: submitImmediately,
        items: [
          {
            productId: productId || undefined,
            itemName,
            pricingMethod,
            widthFt: Number(widthFt),
            heightFt: Number(heightFt),
            quantity: Number(quantity),
            estimatedWeightKg: Number(estimatedWeightKg),
            materialPreference,
            finishSpec,
            installationRequired,
          },
        ],
      }),
    onSuccess: (created) => {
      setFeedbackMsg(`Created quotation ${created.quotationNumber} (₹${created.totalAmount})`);
      void queryClient.invalidateQueries({ queryKey: ["admin-quotations"] });
    },
  });

  const submitMut = useMutation({
    mutationFn: (id: string) => quotationsApi.submit(id),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["admin-quotations"] }),
  });

  const approveMut = useMutation({
    mutationFn: (id: string) => quotationsApi.approve(id, "Approved via ERP Admin Console"),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["admin-quotations"] }),
  });

  const rejectMut = useMutation({
    mutationFn: (id: string) => quotationsApi.reject(id, "Revision requested", false),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["admin-quotations"] }),
  });

  const convertOrderMut = useMutation({
    mutationFn: (id: string) => ordersApi.createFromQuotation(id),
    onSuccess: (order) => {
      setFeedbackMsg(`Converted quotation into Order ${order.orderNumber} & Work Order ${order.workOrderNumber}`);
      void queryClient.invalidateQueries({ queryKey: ["admin-quotations"] });
      void queryClient.invalidateQueries({ queryKey: ["admin-orders"] });
    },
  });

  const handlePickProduct = (selectedId: string) => {
    setProductId(selectedId);
    const prod = productsQuery.data?.items.find((p) => p.id === selectedId);
    if (prod) {
      setItemName(prod.name);
      if (prod.materialType) setMaterialPreference(prod.materialType);
      if (prod.defaultWidthFt) setWidthFt(String(prod.defaultWidthFt));
      if (prod.defaultHeightFt) setHeightFt(String(prod.defaultHeightFt));
      if (prod.estimatedWeightKg) setEstimatedWeightKg(String(prod.estimatedWeightKg));
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Quotations & Approval Workflow"
        description="Draft quotations from AI enquiries or product templates, calculate KG/Sq.ft. costs, approve, and convert to fabrication orders."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Quotations" },
        ]}
      />

      <PriceDisclaimer />

      {feedbackMsg && (
        <div className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-2.5 text-sm text-emerald-900">
          {feedbackMsg}
        </div>
      )}

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Plus className="h-4 w-4 text-[#F97316]" />
            Create Customer Quotation
          </CardTitle>
          <CardDescription>Supports both Area (Sq.ft.) and Material (KG) calculation modes.</CardDescription>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              createQuoteMut.mutate();
            }}
            className="grid grid-cols-1 gap-4 sm:grid-cols-3"
          >
            <div className="space-y-1.5">
              <Label>Customer</Label>
              <select
                value={customerId}
                onChange={(e) => setCustomerId(e.target.value)}
                required
                className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
              >
                <option value="">Select customer...</option>
                {(customersQuery.data?.items ?? []).map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.fullName} ({c.customerCode})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1.5">
              <Label>Linked AI Enquiry (Optional)</Label>
              <select
                value={enquiryId}
                onChange={(e) => setEnquiryId(e.target.value)}
                className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
              >
                <option value="">None / Direct Quote</option>
                {(enquiriesQuery.data?.items ?? []).map((eq) => (
                  <option key={eq.id} value={eq.id}>
                    {eq.enquiryNumber} — {eq.customerName}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1.5">
              <Label>Catalog Product</Label>
              <select
                value={productId}
                onChange={(e) => handlePickProduct(e.target.value)}
                className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
              >
                <option value="">Custom Item</option>
                {(productsQuery.data?.items ?? []).map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.sku} — {p.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-1.5">
              <Label>Line Item Name</Label>
              <Input value={itemName} onChange={(e) => setItemName(e.target.value)} required />
            </div>
            <div className="space-y-1.5">
              <Label>Pricing Method</Label>
              <select
                value={pricingMethod}
                onChange={(e) => setPricingMethod(e.target.value as "AREA_BASED" | "MATERIAL_BASED")}
                className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
              >
                <option value="AREA_BASED">Area (Sq.ft.)</option>
                <option value="MATERIAL_BASED">Weight (Kg)</option>
              </select>
            </div>
            <div className="grid grid-cols-3 gap-2">
              <div className="space-y-1.5">
                <Label>W (ft)</Label>
                <Input type="number" step="0.1" value={widthFt} onChange={(e) => setWidthFt(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label>H (ft)</Label>
                <Input type="number" step="0.1" value={heightFt} onChange={(e) => setHeightFt(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label>Qty</Label>
                <Input type="number" min="1" value={quantity} onChange={(e) => setQuantity(e.target.value)} />
              </div>
            </div>

            <div className="space-y-1.5">
              <Label>Est. Weight (kg)</Label>
              <Input type="number" step="1" value={estimatedWeightKg} onChange={(e) => setEstimatedWeightKg(e.target.value)} />
            </div>
            <div className="space-y-1.5">
              <Label>Material</Label>
              <Input value={materialPreference} onChange={(e) => setMaterialPreference(e.target.value)} />
            </div>
            <div className="grid grid-cols-2 gap-2">
              <div className="space-y-1.5">
                <Label>Finish</Label>
                <Input value={finishSpec} onChange={(e) => setFinishSpec(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label>Km</Label>
                <Input type="number" value={distanceKm} onChange={(e) => setDistanceKm(e.target.value)} />
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-5 sm:col-span-2 text-xs text-[#334155]">
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={installationRequired}
                  onChange={(e) => setInstallationRequired(e.target.checked)}
                />
                Include Installation
              </label>
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={submitImmediately}
                  onChange={(e) => setSubmitImmediately(e.target.checked)}
                />
                Submit for Approval Immediately
              </label>
            </div>

            <div>
              <Button type="submit" disabled={createQuoteMut.isPending} className="w-full">
                {createQuoteMut.isPending ? "Generating..." : "Create Quotation"}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <FileText className="h-4 w-4 text-[#2563EB]" />
            Quotations Register ({quotesQuery.data?.length ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent>
          {quotesQuery.isLoading ? (
            <p className="text-sm text-[#64748B]">Loading quotations...</p>
          ) : (quotesQuery.data ?? []).length === 0 ? (
            <p className="text-sm text-[#64748B]">No quotations created yet.</p>
          ) : (
            <div className="space-y-4">
              {quotesQuery.data!.map((q) => (
                <div key={q.id} className="rounded-lg border border-[#E2E8F0] p-4 space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold text-[#0F172A]">{q.quotationNumber}</span>
                        <Badge variant="neutral">v{q.versionNumber}</Badge>
                        <StatusBadge status={q.status} />
                      </div>
                      <p className="text-xs text-[#64748B] mt-0.5">
                        Customer: <strong>{q.customerName}</strong> • Weight: {q.estimatedTotalWeightKg} kg • GST:{" "}
                        {q.gstRatePercent}% (₹{q.gstAmount}) • Grand Total:{" "}
                        <strong className="text-[#0F172A]">₹{q.totalAmount.toLocaleString("en-IN")}</strong>
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      {q.status === "DRAFT" && (
                        <Button size="sm" variant="outline" onClick={() => submitMut.mutate(q.id)}>
                          <Send className="mr-1 h-3.5 w-3.5" /> Submit
                        </Button>
                      )}
                      {q.status === "PENDING_APPROVAL" && (
                        <>
                          <Button size="sm" onClick={() => approveMut.mutate(q.id)}>
                            <CheckCircle2 className="mr-1 h-3.5 w-3.5" /> Approve
                          </Button>
                          <Button size="sm" variant="destructive" onClick={() => rejectMut.mutate(q.id)}>
                            <XCircle className="mr-1 h-3.5 w-3.5" /> Request Revision
                          </Button>
                        </>
                      )}
                      {(q.status === "APPROVED" || q.status === "SENT_TO_CUSTOMER" || q.status === "ACCEPTED") && (
                        <Button size="sm" variant="default" onClick={() => convertOrderMut.mutate(q.id)}>
                          <ShoppingCart className="mr-1 h-3.5 w-3.5" /> Convert to Order
                        </Button>
                      )}
                    </div>
                  </div>
                  <div className="grid grid-cols-1 gap-2 rounded bg-[#F8FAFC] p-2.5 text-xs sm:grid-cols-2">
                    {q.items.map((item) => (
                      <div key={item.id} className="flex justify-between">
                        <span>
                          {item.itemName} ({item.pricingMethod} • Qty {item.quantity})
                        </span>
                        <strong>₹{item.lineTotal}</strong>
                      </div>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
