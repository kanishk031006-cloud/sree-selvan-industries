import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import {
  CheckCircle2,
  ClipboardCheck,
  CreditCard,
  Factory,
  FileSpreadsheet,
  FileText,
  IndianRupee,
  LogIn,
  Truck,
  XCircle,
} from "lucide-react";
import { deliveriesApi, invoicesApi, notificationsApi, ordersApi, paymentsApi, productionApi, quotationsApi } from "@shared/api/erpApi";
import { PriceDisclaimer } from "@shared/components/common/PriceDisclaimer";
import { StatusBadge } from "@shared/components/common/StatusBadge";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { StatCard } from "@shared/components/dashboard/StatCard";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { useAuth } from "@shared/contexts/AuthContext";
import { COMPANY_PROFILE } from "@/data/companyProfile";

function CustomerAuthBanner({ error }: { error?: unknown }) {
  const { user } = useAuth();

  if (!user) {
    return (
      <Card className="border-orange-200 bg-orange-50/80">
        <CardContent className="flex flex-wrap items-center justify-between gap-3 py-4 text-xs text-orange-950">
          <div>
            <p className="font-semibold text-sm">Customer Sign-In Required for Live Portal Records</p>
            <p className="text-orange-900/80">
              Sign in or register as a Customer (or book via Cash on Delivery in Products) to view synced records across Orders, Production, Invoices, Payments, and Deliveries.
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <Link to="/customer/products">
              <Button size="sm" variant="default">Browse Products &amp; Pay COD</Button>
            </Link>
            <Link to="/portal">
              <Button size="sm" variant="outline" className="bg-white">
                <LogIn className="mr-1.5 h-3.5 w-3.5" /> Sign In / Register
              </Button>
            </Link>
          </div>
        </CardContent>
      </Card>
    );
  }

  if (error) {
    return (
      <Card className="border-red-200 bg-red-50">
        <CardContent className="py-3 text-xs text-red-800">
          {error instanceof Error ? error.message : "Unable to load customer records."}
        </CardContent>
      </Card>
    );
  }

  return null;
}

export function CustomerDashboardPage() {
  const { user } = useAuth();
  const enabled = Boolean(user);
  const uid = user?.userId ?? "anon";
  const quotesQuery = useQuery({ queryKey: ["cust-dash-quotes", uid], queryFn: () => quotationsApi.list(), enabled, refetchOnMount: "always" });
  const ordersQuery = useQuery({ queryKey: ["cust-dash-orders", uid], queryFn: () => ordersApi.list(), enabled, refetchOnMount: "always" });
  const invoicesQuery = useQuery({ queryKey: ["cust-dash-invoices", uid], queryFn: () => invoicesApi.list(), enabled, refetchOnMount: "always" });
  const deliveriesQuery = useQuery({ queryKey: ["cust-dash-deliveries", uid], queryFn: () => deliveriesApi.list(), enabled, refetchOnMount: "always" });
  const notifQuery = useQuery({ queryKey: ["cust-dash-notif", uid], queryFn: () => notificationsApi.list(), enabled, refetchOnMount: "always" });

  const dueAmount = (invoicesQuery.data ?? []).reduce((sum, inv) => sum + inv.outstandingBalance, 0);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Customer Portal Dashboard"
        description="Track your steel quotations, active fabrication progress, GST invoices, payments, and site deliveries."
        breadcrumbs={[{ label: "Home", to: "/" }, { label: "Customer Dashboard" }]}
      />

      <CustomerAuthBanner error={ordersQuery.error ?? invoicesQuery.error ?? deliveriesQuery.error} />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          title="My Quotations"
          value={quotesQuery.data?.length ?? 0}
          subtitle="Pending or approved quotes"
          icon={FileText}
          tone="default"
        />
        <StatCard
          title="Active Orders"
          value={ordersQuery.data?.length ?? 0}
          subtitle="Confirmed steel projects"
          icon={ClipboardCheck}
          tone="orange"
        />
        <StatCard
          title="Balance Due"
          value={`₹${dueAmount.toLocaleString("en-IN")}`}
          subtitle={`${invoicesQuery.data?.length ?? 0} GST invoices`}
          icon={IndianRupee}
          tone="warning"
        />
        <StatCard
          title="Deliveries"
          value={deliveriesQuery.data?.length ?? 0}
          subtitle={`${notifQuery.data?.unreadCount ?? 0} unread alerts`}
          icon={Truck}
          tone="success"
        />
      </div>

      <div className="flex flex-wrap gap-2">
        {[
          { label: "Browse 45 Products & Raw Materials", to: "/customer/products" },
          { label: "Ask AI Quotation Assistant", to: "/customer/ai-quotation" },
          { label: "Review Quotations", to: "/customer/quotations" },
          { label: "Track Production Stages", to: "/customer/production" },
          { label: "Pay Invoice Online", to: "/customer/payments" },
        ].map((link) => (
          <Link key={link.to} to={link.to}>
            <Button size="sm" variant="outline">{link.label}</Button>
          </Link>
        ))}
      </div>

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="text-base">Recent Orders &amp; Production Snapshot</CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          {(ordersQuery.data ?? []).length === 0 ? (
            <p className="text-xs text-[#64748B]">
              No active orders yet. Request a quote from Products or AI Assistant to begin.
            </p>
          ) : (
            ordersQuery.data!.map((o) => (
              <div key={o.id} className="rounded-lg border border-[#E2E8F0] p-3 text-xs space-y-2">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-semibold text-[#0F172A]">{o.orderNumber}</span>
                  <div className="flex items-center gap-2">
                    <StatusBadge status={o.status} />
                    <Badge variant="default">{o.workOrderStage} ({o.progressPercent}%)</Badge>
                  </div>
                </div>
                <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
                  <div className="h-full rounded-full bg-[#F97316]" style={{ width: `${o.progressPercent}%` }} />
                </div>
              </div>
            ))
          )}
        </CardContent>
      </Card>

      <Card className="border-[#E2E8F0] bg-[#F8FAFC]">
        <CardContent className="flex flex-col items-start justify-between gap-3 py-4 text-xs sm:flex-row sm:items-center">
          <div className="space-y-1">
            <p className="font-display text-sm font-bold text-[#0F172A]">
              {COMPANY_PROFILE.name} — Workshop Support
            </p>
            <p className="text-[#475569]">
              {COMPANY_PROFILE.contact.streetAddress} •{" "}
              <a href={`tel:${COMPANY_PROFILE.contact.phones[0].tel}`} className="font-semibold text-[#0F172A] hover:text-[#F97316]">
                {COMPANY_PROFILE.contact.phones[0].display}
              </a>{" "}
              |{" "}
              <a href={`tel:${COMPANY_PROFILE.contact.phones[1].tel}`} className="font-semibold text-[#0F172A] hover:text-[#F97316]">
                {COMPANY_PROFILE.contact.phones[1].display}
              </a>{" "}
              •{" "}
              <a href={`mailto:${COMPANY_PROFILE.contact.email}`} className="text-[#2563EB] hover:underline">
                {COMPANY_PROFILE.contact.email}
              </a>
            </p>
          </div>
          <Link to="/contact">
            <Button size="sm" variant="outline" className="bg-white">
              Contact Workshop
            </Button>
          </Link>
        </CardContent>
      </Card>
    </div>
  );
}

export function CustomerQuotationsPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const quotesQuery = useQuery({
    queryKey: ["customer-quotations", user?.userId ?? "anon"],
    queryFn: () => quotationsApi.list(),
    enabled: Boolean(user),
    refetchOnMount: "always",
  });
  const [feedback, setFeedback] = useState<Record<string, string>>({});

  const respondMut = useMutation({
    mutationFn: ({
      id,
      decision,
      fb,
    }: {
      id: string;
      decision: "ACCEPTED" | "CUSTOMER_CHANGE_REQUESTED" | "REJECTED_BY_CUSTOMER";
      fb?: string;
    }) => quotationsApi.customerRespond(id, decision, fb),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["customer-quotations"] }),
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="My Quotations"
        description="Inspect itemized MS/SS pricing, GST totals, and accept or request revisions directly."
      />
      <PriceDisclaimer />
      <CustomerAuthBanner error={quotesQuery.error} />
      {(quotesQuery.data ?? []).length === 0 ? (
        <Card className="border-[#E2E8F0]">
          <CardContent className="py-8 text-sm text-[#64748B]">
            No formal quotations assigned to your account yet.
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-4">
          {quotesQuery.data!.map((q) => (
            <Card key={q.id} className="border-[#E2E8F0]">
              <CardHeader>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <CardTitle className="flex flex-wrap items-center gap-2 text-base">
                      {q.quotationNumber}
                      <StatusBadge status={q.status} />
                    </CardTitle>
                    <p className="text-xs text-[#64748B] mt-1">
                      Subtotal ₹{q.subtotalAmount} + GST ({q.gstRatePercent}%) ₹{q.gstAmount} •{" "}
                      <strong className="text-[#0F172A]">Total ₹{q.totalAmount.toLocaleString("en-IN")}</strong>
                    </p>
                  </div>
                  {(q.status === "APPROVED" || q.status === "SENT_TO_CUSTOMER") && (
                    <div className="flex flex-wrap gap-2">
                      <Button
                        size="sm"
                        onClick={() => respondMut.mutate({ id: q.id, decision: "ACCEPTED", fb: feedback[q.id] })}
                      >
                        <CheckCircle2 className="mr-1 h-3.5 w-3.5" /> Accept Quote
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() =>
                          respondMut.mutate({
                            id: q.id,
                            decision: "CUSTOMER_CHANGE_REQUESTED",
                            fb: feedback[q.id] || "Please adjust specs",
                          })
                        }
                      >
                        Request Change
                      </Button>
                      <Button
                        size="sm"
                        variant="destructive"
                        onClick={() => respondMut.mutate({ id: q.id, decision: "REJECTED_BY_CUSTOMER", fb: feedback[q.id] })}
                      >
                        <XCircle className="mr-1 h-3.5 w-3.5" /> Decline
                      </Button>
                    </div>
                  )}
                </div>
              </CardHeader>
              <CardContent className="space-y-3 text-xs">
                <div className="rounded bg-[#F8FAFC] p-3 space-y-1">
                  {q.items.map((item) => (
                    <div key={item.id} className="flex justify-between">
                      <span>{item.itemName} (Qty {item.quantity} • {item.pricingMethod})</span>
                      <strong>₹{item.lineTotal}</strong>
                    </div>
                  ))}
                </div>
                {(q.status === "APPROVED" || q.status === "SENT_TO_CUSTOMER") && (
                  <Input
                    placeholder="Optional notes or revision request for workshop..."
                    value={feedback[q.id] ?? ""}
                    onChange={(e) => setFeedback((p) => ({ ...p, [q.id]: e.target.value }))}
                  />
                )}
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}

export function CustomerOrdersPage() {
  const { user } = useAuth();
  const ordersQuery = useQuery({
    queryKey: ["customer-orders", user?.userId ?? "anon"],
    queryFn: () => ordersApi.list(),
    enabled: Boolean(user),
    refetchOnMount: "always",
  });

  return (
    <div className="space-y-6">
      <PageHeader title="My Fabrication Orders" description="Track confirmed steel orders, dimensions, and production stage." />
      <CustomerAuthBanner error={ordersQuery.error} />
      <div className="space-y-4">
        {(ordersQuery.data ?? []).map((o) => (
          <Card key={o.id} className="border-[#E2E8F0]">
            <CardHeader>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <CardTitle className="flex flex-wrap items-center gap-2 text-base">
                  {o.orderNumber} <StatusBadge status={o.status} />
                </CardTitle>
                <span className="font-bold text-sm text-[#0F172A]">₹{o.totalAmount.toLocaleString("en-IN")}</span>
              </div>
              <p className="text-xs text-[#64748B]">
                Work Order: {o.workOrderNumber ?? "-"} • Stage: {o.workOrderStage} ({o.progressPercent}%)
              </p>
            </CardHeader>
            <CardContent className="space-y-2 text-xs">
              <div className="rounded bg-[#F8FAFC] p-3 space-y-1">
                {o.items.map((item) => (
                  <div key={item.id} className="flex justify-between">
                    <span>{item.itemName} (Qty {item.quantity})</span>
                    <strong>₹{item.lineTotal}</strong>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
        ))}
        {(ordersQuery.data ?? []).length === 0 && (
          <p className="text-sm text-[#64748B]">No fabrication orders found yet.</p>
        )}
      </div>
    </div>
  );
}

export function CustomerProductionPage() {
  const { user } = useAuth();
  const woQuery = useQuery({
    queryKey: ["customer-work-orders", user?.userId ?? "anon"],
    queryFn: () => productionApi.listWorkOrders(),
    enabled: Boolean(user),
    refetchOnMount: "always",
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Live Production Tracker"
        description="Monitor cutting, welding, finishing, and quality inspection updates from our Erode workshop."
      />
      <CustomerAuthBanner error={woQuery.error} />
      <div className="space-y-4">
        {(woQuery.data ?? []).map((wo) => (
          <Card key={wo.id} className="border-[#E2E8F0]">
            <CardHeader>
              <CardTitle className="flex flex-wrap items-center justify-between gap-2 text-base">
                <span className="flex items-center gap-2">
                  <Factory className="h-4 w-4 shrink-0 text-[#F97316]" />
                  {wo.workOrderNumber} (Order {wo.orderNumber})
                </span>
                <Badge variant="default">{wo.currentStage} ({wo.progressPercent}%)</Badge>
              </CardTitle>
              <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-100">
                <div className="h-full rounded-full bg-[#F97316]" style={{ width: `${wo.progressPercent}%` }} />
              </div>
            </CardHeader>
            <CardContent className="space-y-3 text-xs">
              <div>
                <p className="font-semibold text-[#334155]">Workshop Updates</p>
                {wo.updates.length === 0 ? (
                  <p className="text-[#64748B]">Queued for cutting &amp; material preparation.</p>
                ) : (
                  wo.updates.map((u) => (
                    <p key={u.id} className="text-[#475569] mt-1">
                      • <strong>[{u.stageName}]</strong> {u.notes}
                    </p>
                  ))
                )}
              </div>
              {wo.inspections.length > 0 && (
                <div>
                  <p className="font-semibold text-[#334155]">Quality Inspections</p>
                  {wo.inspections.map((q) => (
                    <p key={q.id} className="text-emerald-800 mt-0.5">
                      • {q.result} ({q.inspectorName}): {q.remarks}
                    </p>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>
        ))}
        {(woQuery.data ?? []).length === 0 && (
          <p className="text-sm text-[#64748B]">No active work orders in production yet.</p>
        )}
      </div>
    </div>
  );
}

export function CustomerInvoicesPage() {
  const { user } = useAuth();
  const invoicesQuery = useQuery({
    queryKey: ["customer-invoices", user?.userId ?? "anon"],
    queryFn: () => invoicesApi.list(),
    enabled: Boolean(user),
    refetchOnMount: "always",
  });

  return (
    <div className="space-y-6">
      <PageHeader title="My GST Invoices" description="View tax invoice breakups, GST components, and payment status." />
      <CustomerAuthBanner error={invoicesQuery.error} />
      <div className="space-y-4">
        {(invoicesQuery.data ?? []).map((inv) => {
          const isCod = inv.paymentTerms?.includes("Cash on Delivery");
          return (
          <Card key={inv.id} className="border-[#E2E8F0]">
            <CardHeader>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <CardTitle className="flex flex-wrap items-center gap-2 text-base">
                  <FileSpreadsheet className="h-4 w-4 text-[#2563EB]" />
                  {inv.invoiceNumber}
                  <StatusBadge status={inv.status} />
                  {isCod && <Badge variant="warning">Cash on Delivery</Badge>}
                </CardTitle>
                <div className="text-right text-xs">
                  <p className="text-sm font-bold text-[#0F172A]">₹{inv.totalAmount.toLocaleString("en-IN")}</p>
                  <p className="text-[#64748B]">Due: ₹{inv.outstandingBalance}</p>
                </div>
              </div>
            </CardHeader>
            <CardContent className="flex flex-wrap items-center justify-between gap-3 text-xs">
              <div className="space-y-1">
                <div className="space-x-3 text-[#475569]">
                  <span>CGST ₹{inv.cgstAmount}</span>
                  <span>SGST ₹{inv.sgstAmount}</span>
                  <span>IGST ₹{inv.igstAmount}</span>
                </div>
                {inv.paymentTerms && <p className="text-[#64748B]">{inv.paymentTerms}</p>}
              </div>
              {inv.outstandingBalance > 0 && (
                <Link to="/customer/payments">
                  <Button size="sm">Pay ₹{inv.outstandingBalance}</Button>
                </Link>
              )}
            </CardContent>
          </Card>
          );
        })}
        {(invoicesQuery.data ?? []).length === 0 && (
          <p className="text-sm text-[#64748B]">No GST tax invoices issued yet.</p>
        )}
      </div>
    </div>
  );
}

export function CustomerPaymentsPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const enabled = Boolean(user);
  const uid = user?.userId ?? "anon";
  const paymentsQuery = useQuery({ queryKey: ["customer-payments", uid], queryFn: () => paymentsApi.list(), enabled, refetchOnMount: "always" });
  const invoicesQuery = useQuery({ queryKey: ["customer-pay-invoices", uid], queryFn: () => invoicesApi.list(), enabled, refetchOnMount: "always" });

  const [invoiceId, setInvoiceId] = useState("");
  const [method, setMethod] = useState<"RAZORPAY_UPI" | "RAZORPAY_CARD" | "RAZORPAY_NETBANKING" | "BANK_TRANSFER">(
    "RAZORPAY_UPI"
  );
  const [amount, setAmount] = useState("");

  const payMut = useMutation({
    mutationFn: () =>
      paymentsApi.record({
        invoiceId,
        paymentType: "FULL",
        paymentMethod: method,
        amount: Number(amount),
        notes: "Customer online portal payment",
        confirmImmediately: true,
      }),
    onSuccess: () => {
      setAmount("");
      setInvoiceId("");
      void queryClient.invalidateQueries({ queryKey: ["customer-payments"] });
      void queryClient.invalidateQueries({ queryKey: ["customer-pay-invoices"] });
      void queryClient.invalidateQueries({ queryKey: ["customer-invoices"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader title="Online Payments & Receipts" description="Settle open GST invoices and download receipt numbers." />
      <CustomerAuthBanner error={paymentsQuery.error ?? invoicesQuery.error} />

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <CreditCard className="h-4 w-4 text-[#F97316]" />
            Pay Open Invoice
          </CardTitle>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              payMut.mutate();
            }}
            className="grid grid-cols-1 gap-3 sm:grid-cols-4"
          >
            <select
              value={invoiceId}
              onChange={(e) => {
                setInvoiceId(e.target.value);
                const inv = invoicesQuery.data?.find((i) => i.id === e.target.value);
                if (inv) setAmount(String(inv.outstandingBalance));
              }}
              required
              className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs sm:col-span-2"
            >
              <option value="">Select Invoice to Pay...</option>
              {(invoicesQuery.data ?? [])
                .filter((i) => i.outstandingBalance > 0)
                .map((i) => (
                  <option key={i.id} value={i.id}>
                    {i.invoiceNumber} — Due ₹{i.outstandingBalance}
                  </option>
                ))}
            </select>
            <select
              value={method}
              onChange={(e) =>
                setMethod(
                  e.target.value as "RAZORPAY_UPI" | "RAZORPAY_CARD" | "RAZORPAY_NETBANKING" | "BANK_TRANSFER"
                )
              }
              className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
            >
              <option value="RAZORPAY_UPI">UPI</option>
              <option value="RAZORPAY_CARD">Card</option>
              <option value="RAZORPAY_NETBANKING">NetBanking</option>
              <option value="BANK_TRANSFER">Bank NEFT/IMPS</option>
            </select>
            <div className="flex gap-2">
              <Input type="number" step="0.01" placeholder="Amount ₹" value={amount} onChange={(e) => setAmount(e.target.value)} required />
              <Button size="sm" disabled={!invoiceId || payMut.isPending}>Pay</Button>
            </div>
          </form>
        </CardContent>
      </Card>

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="text-base">Payment History ({paymentsQuery.data?.length ?? 0})</CardTitle>
        </CardHeader>
        <CardContent className="divide-y divide-[#E2E8F0] text-xs">
          {(paymentsQuery.data ?? []).map((p) => {
            const isCod = p.notes?.includes("Cash on Delivery") || (p.paymentMethod === "CASH" && p.status === "PENDING");
            return (
              <div key={p.id} className="flex flex-wrap items-center justify-between gap-2 py-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-[#0F172A]">{p.paymentReference}</span>
                    {isCod && <Badge variant="warning">Cash on Delivery</Badge>}
                  </div>
                  <p className="text-[#64748B] mt-0.5">
                    Invoice {p.invoiceNumber} • {isCod ? "Cash on Delivery" : p.paymentMethod} • Receipt {p.receiptNumber ?? "-"}
                  </p>
                  {p.notes && <p className="text-[#475569] mt-0.5">{p.notes}</p>}
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={p.status} />
                  <strong>₹{p.amount}</strong>
                </div>
              </div>
            );
          })}
          {(paymentsQuery.data ?? []).length === 0 && (
            <p className="py-3 text-sm text-[#64748B]">No payments recorded yet.</p>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

export function CustomerDeliveriesPage() {
  const { user } = useAuth();
  const deliveriesQuery = useQuery({
    queryKey: ["customer-deliveries", user?.userId ?? "anon"],
    queryFn: () => deliveriesApi.list(),
    enabled: Boolean(user),
    refetchOnMount: "always",
  });

  return (
    <div className="space-y-6">
      <PageHeader title="Dispatch & Site Deliveries" description="Track loaded vehicles, transit progress, and site Proof of Delivery." />
      <CustomerAuthBanner error={deliveriesQuery.error} />
      <div className="space-y-4">
        {(deliveriesQuery.data ?? []).map((d) => {
          const isCod = d.deliveryNotes?.includes("Cash on Delivery");
          return (
          <Card key={d.id} className="border-[#E2E8F0]">
            <CardHeader>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <CardTitle className="flex flex-wrap items-center gap-2 text-base">
                  <Truck className="h-4 w-4 text-[#0F766E]" />
                  {d.deliveryNumber} (Order {d.orderNumber})
                </CardTitle>
                <div className="flex items-center gap-2">
                  {isCod && <Badge variant="warning">Cash on Delivery</Badge>}
                  <StatusBadge status={d.status} />
                </div>
              </div>
              <p className="text-xs text-[#64748B]">
                Vehicle: {d.vehicleRegistration ?? "Assigned on Dispatch"} • Dispatch Weight:{" "}
                {d.finalDispatchWeightKg ?? d.estimatedWeightKg ?? 0} kg
              </p>
              {d.deliveryNotes && <p className="text-xs font-medium text-[#334155]">{d.deliveryNotes}</p>}
            </CardHeader>
            <CardContent className="space-y-2 text-xs">
              {d.history.map((h) => (
                <p key={h.id} className="text-[#475569]">• <strong>{h.status}</strong>: {h.notes}</p>
              ))}
              {d.confirmation && (
                <p className="text-emerald-800 font-medium">
                  Delivered to {d.confirmation.receivedByName} ({d.confirmation.receivedByPhone ?? "-"})
                </p>
              )}
            </CardContent>
          </Card>
          );
        })}
        {(deliveriesQuery.data ?? []).length === 0 && (
          <p className="text-sm text-[#64748B]">No dispatches scheduled yet.</p>
        )}
      </div>
    </div>
  );
}
