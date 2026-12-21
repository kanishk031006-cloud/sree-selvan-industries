import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CheckCircle2, CreditCard, FileSpreadsheet, Plus, Truck } from "lucide-react";
import { deliveriesApi, invoicesApi, ordersApi, paymentsApi } from "@shared/api/erpApi";
import { StatusBadge } from "@shared/components/common/StatusBadge";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";

export function InvoicesAdminPage() {
  const queryClient = useQueryClient();
  const invoicesQuery = useQuery({
    queryKey: ["admin-invoices"],
    queryFn: () => invoicesApi.list(),
  });
  const ordersQuery = useQuery({
    queryKey: ["admin-invoice-orders"],
    queryFn: () => ordersApi.list(),
  });
  const [orderId, setOrderId] = useState("");
  const [igst, setIgst] = useState(false);

  const genMut = useMutation({
    mutationFn: () => invoicesApi.generateFromOrder(orderId, { interStateIgst: igst }),
    onSuccess: () => {
      setOrderId("");
      void queryClient.invalidateQueries({ queryKey: ["admin-invoices"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="GST Tax Invoices"
        description="Generate CGST + SGST or IGST tax invoices from confirmed orders and track balance receivables."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Invoices" },
        ]}
      />

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="text-base">Generate Invoice from Order</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-wrap items-center gap-3">
          <select
            value={orderId}
            onChange={(e) => setOrderId(e.target.value)}
            className="h-9 min-w-[260px] rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
          >
            <option value="">Select Order...</option>
            {(ordersQuery.data ?? []).map((o) => (
              <option key={o.id} value={o.id}>
                {o.orderNumber} — {o.customerName} (₹{o.totalAmount})
              </option>
            ))}
          </select>
          <label className="flex items-center gap-2 text-xs text-[#334155]">
            <input type="checkbox" checked={igst} onChange={(e) => setIgst(e.target.checked)} />
            Inter-State IGST (instead of CGST+SGST)
          </label>
          <Button size="sm" disabled={!orderId || genMut.isPending} onClick={() => genMut.mutate()}>
            <FileSpreadsheet className="mr-1.5 h-3.5 w-3.5" /> Generate Tax Invoice
          </Button>
        </CardContent>
      </Card>

      <div className="space-y-4">
        {(invoicesQuery.data ?? []).map((inv) => (
          <Card key={inv.id} className="border-[#E2E8F0]">
            <CardHeader>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <CardTitle className="flex items-center gap-2 text-base">
                    {inv.invoiceNumber}
                    <StatusBadge status={inv.status} />
                  </CardTitle>
                  <p className="text-xs text-[#64748B] mt-1">
                    {inv.customerName} • Order {inv.orderNumber} • Date {inv.invoiceDate}
                  </p>
                </div>
                <div className="text-right text-xs">
                  <p className="text-base font-bold text-[#0F172A]">₹{inv.totalAmount.toLocaleString("en-IN")}</p>
                  <p className="text-[#64748B]">
                    Paid ₹{inv.totalPaid} • Balance <strong className="text-[#F97316]">₹{inv.outstandingBalance}</strong>
                  </p>
                </div>
              </div>
            </CardHeader>
            <CardContent className="space-y-2 text-xs">
              <div className="flex flex-wrap gap-3 text-[#475569]">
                <span>Subtotal: ₹{inv.subtotalAmount}</span>
                <span>CGST: ₹{inv.cgstAmount}</span>
                <span>SGST: ₹{inv.sgstAmount}</span>
                <span>IGST: ₹{inv.igstAmount}</span>
                <span>GST Total: ₹{inv.totalGstAmount}</span>
              </div>
              <div className="rounded bg-[#F8FAFC] p-2.5 space-y-1">
                {inv.items.map((item) => (
                  <div key={item.id} className="flex justify-between">
                    <span>{item.itemName} (HSN {item.hsnSacCode ?? "7308"} • Qty {item.quantity})</span>
                    <strong>₹{item.lineTotal}</strong>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
        ))}
      </div>
    </div>
  );
}

export function PaymentsAdminPage() {
  const queryClient = useQueryClient();
  const paymentsQuery = useQuery({
    queryKey: ["admin-payments"],
    queryFn: () => paymentsApi.list(),
  });
  const invoicesQuery = useQuery({
    queryKey: ["admin-pay-invoices"],
    queryFn: () => invoicesApi.list(),
  });

  const [invoiceId, setInvoiceId] = useState("");
  const [paymentType, setPaymentType] = useState<"ADVANCE" | "PARTIAL" | "FULL">("FULL");
  const [paymentMethod, setPaymentMethod] = useState<
    "CASH" | "RAZORPAY_UPI" | "RAZORPAY_CARD" | "RAZORPAY_NETBANKING" | "BANK_TRANSFER"
  >("CASH");
  const [amount, setAmount] = useState("");
  const [notes, setNotes] = useState("");

  const recordMut = useMutation({
    mutationFn: () =>
      paymentsApi.record({
        invoiceId,
        paymentType,
        paymentMethod,
        amount: Number(amount),
        notes: notes || "Recorded at Admin Counter",
        confirmImmediately: true,
      }),
    onSuccess: () => {
      setAmount("");
      setNotes("");
      void queryClient.invalidateQueries({ queryKey: ["admin-payments"] });
      void queryClient.invalidateQueries({ queryKey: ["admin-invoices"] });
      void queryClient.invalidateQueries({ queryKey: ["admin-pay-invoices"] });
    },
  });

  const confirmMut = useMutation({
    mutationFn: (id: string) => paymentsApi.confirm(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["admin-payments"] });
      void queryClient.invalidateQueries({ queryKey: ["admin-invoices"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Payments & Cash Receipts"
        description="Record Cash, UPI, Card, or Bank Transfer collections and issue receipt numbers."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Payments" },
        ]}
      />

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <CreditCard className="h-4 w-4 text-[#F97316]" />
            Record Payment
          </CardTitle>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              recordMut.mutate();
            }}
            className="grid grid-cols-1 gap-3 sm:grid-cols-5"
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
              <option value="">Select Invoice...</option>
              {(invoicesQuery.data ?? []).map((i) => (
                <option key={i.id} value={i.id}>
                  {i.invoiceNumber} — {i.customerName} (Due ₹{i.outstandingBalance})
                </option>
              ))}
            </select>
            <select
              value={paymentType}
              onChange={(e) => setPaymentType(e.target.value as "ADVANCE" | "PARTIAL" | "FULL")}
              className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
            >
              <option value="ADVANCE">ADVANCE</option>
              <option value="PARTIAL">PARTIAL</option>
              <option value="FULL">FULL</option>
            </select>
            <select
              value={paymentMethod}
              onChange={(e) =>
                setPaymentMethod(
                  e.target.value as "CASH" | "RAZORPAY_UPI" | "RAZORPAY_CARD" | "RAZORPAY_NETBANKING" | "BANK_TRANSFER"
                )
              }
              className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
            >
              <option value="CASH">CASH</option>
              <option value="RAZORPAY_UPI">RAZORPAY_UPI</option>
              <option value="BANK_TRANSFER">BANK_TRANSFER</option>
              <option value="RAZORPAY_CARD">RAZORPAY_CARD</option>
            </select>
            <Input type="number" step="0.01" placeholder="Amount ₹" value={amount} onChange={(e) => setAmount(e.target.value)} required />
            <Input placeholder="Notes / Ref" value={notes} onChange={(e) => setNotes(e.target.value)} className="sm:col-span-4" />
            <Button size="sm" disabled={recordMut.isPending}>
              Record Receipt
            </Button>
          </form>
        </CardContent>
      </Card>

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="text-base">Payment Transactions ({paymentsQuery.data?.length ?? 0})</CardTitle>
        </CardHeader>
        <CardContent className="divide-y divide-[#E2E8F0]">
          {(paymentsQuery.data ?? []).map((p) => {
            const isCod = p.notes?.includes("Cash on Delivery") || (p.paymentMethod === "CASH" && p.status === "PENDING");
            return (
              <div key={p.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-xs">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-[#0F172A]">{p.paymentReference}</span>
                    <StatusBadge status={p.status} />
                    {isCod && <Badge variant="warning">Cash on Delivery</Badge>}
                    {p.receiptNumber && <Badge variant="neutral">Receipt: {p.receiptNumber}</Badge>}
                  </div>
                  <p className="text-[#64748B] mt-0.5">
                    {p.customerName} • Invoice {p.invoiceNumber} • {isCod ? "Cash on Delivery" : p.paymentMethod} ({p.paymentType})
                  </p>
                  {p.notes && <p className="text-[#475569] mt-0.5">{p.notes}</p>}
                </div>
                <div className="flex items-center gap-3">
                  <strong className="text-sm text-[#0F172A]">₹{p.amount.toLocaleString("en-IN")}</strong>
                  {p.status !== "CONFIRMED" && (
                    <Button size="sm" variant="outline" onClick={() => confirmMut.mutate(p.id)}>
                      <CheckCircle2 className="mr-1 h-3.5 w-3.5" /> Confirm Cash Received
                    </Button>
                  )}
                </div>
              </div>
            );
          })}
        </CardContent>
      </Card>
    </div>
  );
}

export function DeliveriesAdminPage() {
  const queryClient = useQueryClient();
  const deliveriesQuery = useQuery({
    queryKey: ["admin-deliveries"],
    queryFn: () => deliveriesApi.list(),
  });
  const vehiclesQuery = useQuery({
    queryKey: ["admin-vehicles"],
    queryFn: () => deliveriesApi.listVehicles(),
  });
  const ordersQuery = useQuery({
    queryKey: ["admin-delivery-orders"],
    queryFn: () => ordersApi.list(),
  });

  // Vehicle form
  const [regNo, setRegNo] = useState("");
  const [vehType, setVehType] = useState("Pickup Van");
  const [capKg, setCapKg] = useState("1500");
  const [driverName, setDriverName] = useState("");

  // Schedule dispatch form
  const [orderId, setOrderId] = useState("");
  const [vehicleId, setVehicleId] = useState("");
  const [dispatchWeightKg, setDispatchWeightKg] = useState("250");
  const [distanceKm, setDistanceKm] = useState("20");

  // POD
  const [podId, setPodId] = useState<string | null>(null);
  const [recvName, setRecvName] = useState("");
  const [recvPhone, setRecvPhone] = useState("");

  const createVehicleMut = useMutation({
    mutationFn: () =>
      deliveriesApi.createVehicle({
        registrationNumber: regNo,
        vehicleType: vehType,
        capacityKg: Number(capKg),
        driverName: driverName || undefined,
      }),
    onSuccess: () => {
      setRegNo("");
      setDriverName("");
      void queryClient.invalidateQueries({ queryKey: ["admin-vehicles"] });
    },
  });

  const scheduleMut = useMutation({
    mutationFn: () =>
      deliveriesApi.schedule({
        orderId,
        vehicleId: vehicleId || undefined,
        dispatchWeightKg: Number(dispatchWeightKg),
        distanceKm: Number(distanceKm),
      }),
    onSuccess: () => {
      setOrderId("");
      void queryClient.invalidateQueries({ queryKey: ["admin-deliveries"] });
    },
  });

  const statusMut = useMutation({
    mutationFn: ({ id, status }: { id: string; status: string }) =>
      deliveriesApi.updateStatus(id, status, `Status updated to ${status}`),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["admin-deliveries"] }),
  });

  const podMut = useMutation({
    mutationFn: (id: string) =>
      deliveriesApi.confirmPod(id, {
        receivedByName: recvName,
        receivedByPhone: recvPhone || undefined,
        remarks: "Signed Proof of Delivery recorded",
      }),
    onSuccess: () => {
      setPodId(null);
      setRecvName("");
      void queryClient.invalidateQueries({ queryKey: ["admin-deliveries"] });
      void queryClient.invalidateQueries({ queryKey: ["admin-delivery-orders"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Dispatch Fleet & Deliveries"
        description="Manage delivery vehicles, schedule steel product dispatches with final transport billing, and capture Proof of Delivery."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Deliveries" },
        ]}
      />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-base">
              <Truck className="h-4 w-4 text-[#F97316]" />
              Fleet Vehicles ({vehiclesQuery.data?.length ?? 0})
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="space-y-1.5 text-xs">
              {(vehiclesQuery.data ?? []).map((v) => (
                <div key={v.id} className="flex justify-between rounded bg-slate-50 px-3 py-2">
                  <span><strong>{v.registrationNumber}</strong> — {v.vehicleType} ({v.capacityKg} kg)</span>
                  <span className="text-[#64748B]">{v.driverName ?? "Unassigned"}</span>
                </div>
              ))}
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createVehicleMut.mutate();
              }}
              className="grid grid-cols-2 gap-2 pt-2 border-t border-[#E2E8F0]"
            >
              <Input placeholder="Reg No (TN-33-...)" value={regNo} onChange={(e) => setRegNo(e.target.value)} required />
              <Input placeholder="Vehicle Type" value={vehType} onChange={(e) => setVehType(e.target.value)} required />
              <Input type="number" placeholder="Capacity Kg" value={capKg} onChange={(e) => setCapKg(e.target.value)} required />
              <Input placeholder="Driver Name" value={driverName} onChange={(e) => setDriverName(e.target.value)} />
              <Button size="sm" className="col-span-2" disabled={createVehicleMut.isPending}>
                <Plus className="mr-1 h-3.5 w-3.5" /> Add Vehicle
              </Button>
            </form>
          </CardContent>
        </Card>

        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-base">Schedule Order Dispatch</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                scheduleMut.mutate();
              }}
              className="grid grid-cols-2 gap-3"
            >
              <div className="col-span-2 space-y-1">
                <Label>Order</Label>
                <select
                  value={orderId}
                  onChange={(e) => setOrderId(e.target.value)}
                  required
                  className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
                >
                  <option value="">Select Order...</option>
                  {(ordersQuery.data ?? []).map((o) => (
                    <option key={o.id} value={o.id}>{o.orderNumber} — {o.customerName}</option>
                  ))}
                </select>
              </div>
              <div className="col-span-2 space-y-1">
                <Label>Vehicle</Label>
                <select
                  value={vehicleId}
                  onChange={(e) => setVehicleId(e.target.value)}
                  className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
                >
                  <option value="">Auto / Customer Pickup</option>
                  {(vehiclesQuery.data ?? []).map((v) => (
                    <option key={v.id} value={v.id}>{v.registrationNumber} ({v.vehicleType})</option>
                  ))}
                </select>
              </div>
              <div className="space-y-1">
                <Label>Dispatch Weight (Kg)</Label>
                <Input type="number" value={dispatchWeightKg} onChange={(e) => setDispatchWeightKg(e.target.value)} />
              </div>
              <div className="space-y-1">
                <Label>Distance (Km)</Label>
                <Input type="number" value={distanceKm} onChange={(e) => setDistanceKm(e.target.value)} />
              </div>
              <Button size="sm" className="col-span-2" disabled={scheduleMut.isPending}>
                Schedule Dispatch
              </Button>
            </form>
          </CardContent>
        </Card>
      </div>

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="text-base">Scheduled Deliveries ({deliveriesQuery.data?.length ?? 0})</CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          {(deliveriesQuery.data ?? []).map((d) => (
            <div key={d.id} className="rounded-lg border border-[#E2E8F0] p-4 space-y-2 text-xs">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-[#0F172A]">{d.deliveryNumber}</span>
                    <StatusBadge status={d.status} />
                    {d.vehicleRegistration && <Badge variant="neutral">{d.vehicleRegistration}</Badge>}
                  </div>
                  <p className="text-[#64748B] mt-0.5">
                    Order {d.orderNumber} • {d.customerName} • Weight: {d.finalDispatchWeightKg ?? d.estimatedWeightKg ?? 0} kg •
                    Transport: ₹{d.finalTransportAmount}
                  </p>
                  {d.deliveryNotes && <p className="text-[#334155] font-medium mt-0.5">{d.deliveryNotes}</p>}
                </div>
                <div className="flex flex-wrap gap-2">
                  {d.status !== "OUT_FOR_DELIVERY" && d.status !== "DELIVERED" && (
                    <Button size="sm" variant="outline" onClick={() => statusMut.mutate({ id: d.id, status: "OUT_FOR_DELIVERY" })}>
                      Mark Out for Delivery
                    </Button>
                  )}
                  {d.status !== "DELIVERED" && (
                    <Button size="sm" onClick={() => setPodId(podId === d.id ? null : d.id)}>
                      Confirm POD
                    </Button>
                  )}
                </div>
              </div>
              {podId === d.id && (
                <div className="grid grid-cols-1 gap-2 rounded bg-[#F8FAFC] p-3 sm:grid-cols-3">
                  <Input placeholder="Received By Name" value={recvName} onChange={(e) => setRecvName(e.target.value)} />
                  <Input placeholder="Receiver Phone" value={recvPhone} onChange={(e) => setRecvPhone(e.target.value)} />
                  <Button size="sm" disabled={!recvName.trim()} onClick={() => podMut.mutate(d.id)}>
                    Save Proof of Delivery
                  </Button>
                </div>
              )}
              {d.confirmation && (
                <p className="text-emerald-800">
                  Delivered to <strong>{d.confirmation.receivedByName}</strong> ({d.confirmation.receivedByPhone ?? "-"})
                </p>
              )}
            </div>
          ))}
        </CardContent>
      </Card>
    </div>
  );
}
