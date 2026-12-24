import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import {
  Banknote,
  CheckCircle2,
  CreditCard,
  Loader2,
  Minus,
  Plus,
  Printer,
  ShoppingCart,
  Trash2,
  X,
} from "lucide-react";
import { authApi } from "@shared/api/phase2Api";
import { productsApi } from "@shared/api/phase3Api";
import { ordersApi } from "@shared/api/erpApi";
import { useAuth } from "@shared/contexts/AuthContext";
import {
  computeCartLine,
  type CartItem,
  type CartPricingUnit,
  type CheckoutPaymentWay,
  useCart,
} from "@/contexts/CartContext";
import { UpiPaymentPanel } from "@/components/catalog/UpiPaymentPanel";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import type { CartCheckoutResponse } from "@shared/types/api";

async function resolveLiveCartItems(
  cartItems: CartItem[],
  patchItem: (cartKey: string, patch: Partial<CartItem>) => void
): Promise<CartItem[]> {
  if (cartItems.length === 0) return cartItems;
  const needsProducts = cartItems.some((i) => i.itemKind === "PRODUCT" || Boolean(i.productId));
  const needsMaterials = cartItems.some((i) => i.itemKind === "RAW_MATERIAL" || Boolean(i.materialId));

  try {
    const [prodPage, rawMats] = await Promise.all([
      needsProducts ? productsApi.list({ size: 100 }) : Promise.resolve(null),
      needsMaterials ? productsApi.listRawMaterials() : Promise.resolve(null),
    ]);

    const liveProducts = prodPage?.items ?? [];
    const liveMaterials = rawMats ?? [];
    const prodById = new Map(liveProducts.map((p) => [p.id, p]));
    const prodBySku = new Map(liveProducts.map((p) => [(p.sku ?? "").trim().toUpperCase(), p]));
    const prodByName = new Map(liveProducts.map((p) => [(p.name ?? "").trim().toLowerCase(), p]));
    const matById = new Map(liveMaterials.map((m) => [m.id, m]));
    const matByCode = new Map(liveMaterials.map((m) => [(m.materialCode ?? "").trim().toUpperCase(), m]));
    const matByName = new Map(liveMaterials.map((m) => [(m.name ?? "").trim().toLowerCase(), m]));

    return cartItems.map((item) => {
      if (item.itemKind === "RAW_MATERIAL" || (!item.productId && item.materialId)) {
        if (item.materialId && matById.has(item.materialId)) {
          return item;
        }
        const match =
          matByCode.get((item.skuOrCode ?? "").trim().toUpperCase()) ??
          matByName.get((item.name ?? "").trim().toLowerCase());
        if (match && match.id !== item.materialId) {
          patchItem(item.cartKey, { materialId: match.id });
          return { ...item, materialId: match.id };
        }
        return item;
      }

      if (item.productId && prodById.has(item.productId)) {
        return item;
      }
      const match =
        prodBySku.get((item.skuOrCode ?? "").trim().toUpperCase()) ??
        prodByName.get((item.name ?? "").trim().toLowerCase());
      if (match && match.id !== item.productId) {
        patchItem(item.cartKey, { productId: match.id });
        return { ...item, productId: match.id };
      }
      return item;
    });
  } catch {
    return cartItems;
  }
}

export function CartCheckoutDrawer() {
  const queryClient = useQueryClient();
  const { user, applyAuthSession, logout } = useAuth();
  const {
    items,
    isOpen,
    setIsOpen,
    paymentWay,
    setPaymentWay,
    pendingAction,
    clearPendingAction,
    updateItem,
    removeItem,
    clearCart,
    subtotalAmount,
    gstAmount,
    totalAmount,
    itemCount,
  } = useCart();

  const [onlineMethod, setOnlineMethod] = useState<
    "RAZORPAY_UPI" | "RAZORPAY_CARD" | "RAZORPAY_NETBANKING" | "BANK_TRANSFER"
  >("RAZORPAY_UPI");
  const [paymentType, setPaymentType] = useState<"FULL" | "ADVANCE">("FULL");
  const [interStateIgst, setInterStateIgst] = useState(false);
  const [customerNotes, setCustomerNotes] = useState("");
  const [upiUtrRef, setUpiUtrRef] = useState("");
  const [receipt, setReceipt] = useState<CartCheckoutResponse | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const lastHandledActionTsRef = useRef<number>(0);
  const drawerBodyRef = useRef<HTMLDivElement>(null);

  // Inline auth fields when user is not signed in yet
  const [authTab, setAuthTab] = useState<"register" | "login">("register");
  const [loginId, setLoginId] = useState("");
  const [loginPassword, setLoginPassword] = useState("");
  const [regName, setRegName] = useState("");
  const [regPhone, setRegPhone] = useState("");
  const [regEmail, setRegEmail] = useState("");
  const [regCity, setRegCity] = useState("Erode");
  const [regPassword, setRegPassword] = useState("");
  const [authBusy, setAuthBusy] = useState(false);

  const payableAmount =
    paymentWay === "COD"
      ? totalAmount
      : paymentType === "ADVANCE"
        ? Math.round((totalAmount * 0.5 + Number.EPSILON) * 100) / 100
        : totalAmount;

  const checkoutMut = useMutation({
    mutationFn: async (override?: { way?: CheckoutPaymentWay } | void) => {
      const effectiveWay = override?.way ?? paymentWay;
      const effectivePayable =
        effectiveWay === "COD"
          ? totalAmount
          : paymentType === "ADVANCE"
            ? Math.round((totalAmount * 0.5 + Number.EPSILON) * 100) / 100
            : totalAmount;
      const effectiveMethod = effectiveWay === "COD" ? "CASH_ON_DELIVERY" : onlineMethod;
      const resolvedItems = await resolveLiveCartItems(items, updateItem);
      const noteParts: string[] = [];
      if (effectiveWay === "ONLINE" && effectiveMethod === "RAZORPAY_UPI" && upiUtrRef.trim()) {
        noteParts.push(`GPay UTR Ref: ${upiUtrRef.trim()}`);
      }
      if (customerNotes.trim()) {
        noteParts.push(customerNotes.trim());
      }
      return ordersApi.cartCheckout({
        items: resolvedItems.map((item) => ({
          productId: item.productId,
          materialId: item.materialId,
          skuOrCode: item.skuOrCode,
          pricingUnit: item.pricingUnit,
          weightKg: item.pricingUnit === "KG" ? item.weightKg : undefined,
          widthFt: item.pricingUnit === "SQFT" ? item.widthFt : undefined,
          heightFt: item.pricingUnit === "SQFT" ? item.heightFt : undefined,
          areaSqft: item.pricingUnit === "SQFT" ? item.areaSqft : undefined,
          steps: item.pricingUnit === "STEP" ? item.steps ?? 12 : undefined,
          quantity: item.quantity,
        })),
        paymentMethod: effectiveMethod,
        paymentType: effectiveWay === "COD" ? "FULL" : paymentType,
        paymentAmount: effectivePayable,
        interStateIgst,
        customerNotes: noteParts.length > 0 ? noteParts.join(" | ") : undefined,
      });
    },
    onSuccess: async (res) => {
      setErrorMsg(null);
      setReceipt(res);
      setUpiUtrRef("");
      clearCart();
      await queryClient.invalidateQueries();
      await queryClient.refetchQueries({ type: "active" });
    },
    onError: (err) => {
      setErrorMsg(err instanceof Error ? err.message : "Failed to complete checkout payment.");
    },
  });

  useEffect(() => {
    if (isOpen && items.length > 0) {
      void resolveLiveCartItems(items, updateItem);
    }
    // Sync stale catalog UUIDs once whenever drawer opens
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isOpen]);

  useEffect(() => {
    if (items.length > 0 && receipt) {
      setReceipt(null);
    }
  }, [items.length, receipt]);

  useEffect(() => {
    if (receipt && drawerBodyRef.current) {
      drawerBodyRef.current.scrollTo({ top: 0, behavior: "smooth" });
    }
  }, [receipt]);

  const { mutate: executeCheckout, isPending: isCheckoutPending } = checkoutMut;

  useEffect(() => {
    if (!pendingAction || pendingAction.ts === lastHandledActionTsRef.current) {
      return;
    }
    lastHandledActionTsRef.current = pendingAction.ts;
    const actionMode = pendingAction.mode;
    clearPendingAction();
    setReceipt(null);
    setErrorMsg(null);

    if (actionMode === "COD" && user && items.length > 0 && !isCheckoutPending) {
      executeCheckout({ way: "COD" });
    }
  }, [pendingAction, user, items.length, clearPendingAction, executeCheckout, isCheckoutPending]);

  const handleAuthAndCheckout = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setAuthBusy(true);
    try {
      const authRes =
        authTab === "login"
          ? await authApi.login({
              identifier: loginId,
              password: loginPassword,
              portalType: "CUSTOMER",
            })
          : await authApi.registerCustomer({
              customerType: "INDIVIDUAL",
              fullName: regName,
              phone: regPhone,
              email: regEmail.trim() || undefined,
              city: regCity,
              state: "Tamil Nadu",
              password: regPassword,
            });
      applyAuthSession(authRes);
      await checkoutMut.mutateAsync({ way: paymentWay });
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Authentication or checkout failed.";
      if (authTab === "register" && /already registered/i.test(msg)) {
        setLoginId((prev) => prev || regPhone.trim() || regEmail.trim());
        setAuthTab("login");
        setErrorMsg(
          `This mobile number or email is already registered. Please enter your password and click "${
            paymentWay === "COD" ? "Sign In & Place COD Order" : "Sign In & Pay Online"
          }".`
        );
      } else {
        setErrorMsg(msg);
      }
    } finally {
      setAuthBusy(false);
    }
  };

  return (
    <>
      {/* Floating Cart Bar when closed */}
      {itemCount > 0 && !isOpen && (
        <div className="fixed inset-x-4 bottom-4 z-40 sm:inset-x-auto sm:bottom-5 sm:right-5">
          <Button
            size="lg"
            onClick={() => {
              setReceipt(null);
              setIsOpen(true);
            }}
            className="h-auto w-full justify-between gap-2 rounded-full bg-[#F97316] px-4 py-3 text-white shadow-2xl hover:bg-[#EA580C] sm:w-auto sm:justify-center sm:gap-3 sm:px-5 sm:py-3.5"
          >
            <span className="inline-flex items-center gap-2 truncate font-semibold">
              <ShoppingCart className="h-5 w-5 shrink-0" />
              <span className="truncate">
                Cart ({itemCount}) • ₹{totalAmount.toLocaleString("en-IN")}
              </span>
            </span>
            <span className="shrink-0 rounded-full bg-white/20 px-2.5 py-0.5 text-xs">Checkout &amp; Pay</span>
          </Button>
        </div>
      )}

      {/* Slide-Over Cart & Checkout Drawer */}
      {isOpen && (
        <div className="fixed inset-0 z-50 flex justify-end">
          <div className="fixed inset-0 bg-slate-950/60 backdrop-blur-xs" onClick={() => setIsOpen(false)} />
          <aside className="relative z-10 flex h-full w-full max-w-xl flex-col bg-white shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3.5 sm:px-5 sm:py-4">
              <div className="flex items-center gap-2 min-w-0">
                <ShoppingCart className="h-5 w-5 shrink-0 text-[#F97316]" />
                <h2 className="truncate text-base font-bold text-[#0F172A] sm:text-lg">
                  {receipt ? "Order & Payment Receipt" : `Fabrication Cart (${itemCount})`}
                </h2>
              </div>
              <button
                type="button"
                aria-label="Close cart"
                onClick={() => setIsOpen(false)}
                className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-md text-[#64748B] hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div ref={drawerBodyRef} className="flex-1 space-y-5 overflow-y-auto overscroll-contain p-4 sm:p-5">
              {checkoutMut.isPending && (
                <div className="rounded-lg border border-orange-200 bg-orange-50 px-3.5 py-2.5 text-xs font-medium text-orange-900">
                  Booking {paymentWay === "COD" ? "Cash on Delivery" : "Online"} order and updating Orders, Production, Invoices, Payments &amp; Deliveries...
                </div>
              )}

              {errorMsg && (
                <div className="rounded-lg border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs text-red-800">
                  {errorMsg}
                </div>
              )}

              {receipt ? (
                <div className="space-y-4">
                  <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-emerald-950 space-y-2">
                    <div className="flex items-center gap-2 font-bold text-base">
                      <CheckCircle2 className="h-5 w-5 text-emerald-600" />
                      {receipt.paymentStatus === "CONFIRMED"
                        ? "Order Confirmed & Paid Online"
                        : "Order Confirmed (Cash on Delivery)"}
                    </div>
                    <p className="text-xs text-emerald-900">
                      {receipt.paymentStatus === "CONFIRMED"
                        ? "Your online payment is verified, GST tax invoice issued, and fabrication has started."
                        : "Your order is confirmed for Cash on Delivery. Pay cash when your steel delivery arrives."}
                    </p>
                    <div className="grid grid-cols-1 gap-2 pt-2 text-xs sm:grid-cols-2">
                      <div>Order #: <strong>{receipt.orderNumber}</strong></div>
                      <div>Delivery #: <strong>{receipt.deliveryNumber}</strong></div>
                      <div>Invoice #: <strong>{receipt.invoiceNumber}</strong></div>
                      <div>Payment Ref: <strong>{receipt.paymentReference}</strong></div>
                      <div>Receipt #: <strong>{receipt.receiptNumber ?? receipt.paymentReference}</strong></div>
                      <div>
                        Status:{" "}
                        <Badge variant={receipt.paymentStatus === "CONFIRMED" ? "success" : "warning"}>
                          {receipt.paymentStatus === "CONFIRMED" ? "PAID ONLINE" : "CASH ON DELIVERY"}
                        </Badge>
                      </div>
                      <div>Paid Now: <strong>₹{receipt.paidAmount.toLocaleString("en-IN")}</strong></div>
                      <div>
                        {receipt.paymentStatus === "CONFIRMED" ? "Balance Due:" : "Due on Delivery:"}{" "}
                        <strong>₹{receipt.outstandingBalance.toLocaleString("en-IN")}</strong>
                      </div>
                    </div>
                  </div>

                  <div className="rounded-lg border border-slate-200 p-3 space-y-1.5 text-xs">
                    <p className="font-semibold text-[#0F172A]">Ordered Line Items</p>
                    {receipt.items.map((it) => (
                      <div key={it.id} className="flex justify-between text-[#475569]">
                        <span>{it.itemName} (Qty {it.quantity})</span>
                        <strong className="text-[#0F172A]">₹{it.lineTotal.toLocaleString("en-IN")}</strong>
                      </div>
                    ))}
                  </div>

                  <div className="space-y-2">
                    <p className="text-[11px] font-semibold text-[#475569]">Updated Modules — Open Directly:</p>
                    <div className="flex flex-wrap gap-1.5">
                      <Button size="sm" variant="outline" onClick={() => window.print()}>
                        <Printer className="mr-1.5 h-3.5 w-3.5" /> Print
                      </Button>
                      {(
                        user?.roles?.some((r) => ["OWNER", "ADMIN", "MANAGER"].includes(r))
                          ? [
                              { label: "Orders", to: "/orders" },
                              { label: "Production", to: "/production" },
                              { label: "Invoices", to: "/invoices" },
                              { label: "Payments", to: "/payments" },
                              { label: "Deliveries", to: "/deliveries" },
                              { label: "Notifications", to: "/notifications" },
                            ]
                          : [
                              { label: "Orders", to: "/customer/orders" },
                              { label: "Production", to: "/customer/production" },
                              { label: "Invoices", to: "/customer/invoices" },
                              { label: "Payments", to: "/customer/payments" },
                              { label: "Deliveries", to: "/customer/deliveries" },
                              { label: "Notifications", to: "/customer/notifications" },
                            ]
                      ).map((m) => (
                        <Link key={m.to} to={m.to} onClick={() => setIsOpen(false)}>
                          <Button size="sm" variant="default">
                            {m.label}
                          </Button>
                        </Link>
                      ))}
                    </div>
                  </div>
                </div>
              ) : items.length === 0 ? (
                <div className="py-16 text-center space-y-2">
                  <ShoppingCart className="mx-auto h-10 w-10 text-slate-300" />
                  <p className="text-sm font-medium text-[#334155]">Your cart is empty</p>
                  <p className="text-xs text-[#64748B]">
                    Select a fabrication product or raw material, adjust required Kg or Sq.ft., and click Add to Cart.
                  </p>
                </div>
              ) : (
                <>
                  {/* Line Items */}
                  <div className="space-y-3">
                    {items.map((item) => {
                      const line = computeCartLine(item);
                      const measureValue =
                        item.pricingUnit === "KG"
                          ? item.weightKg
                          : item.pricingUnit === "SQFT"
                            ? item.areaSqft
                            : item.pricingUnit === "STEP"
                              ? item.steps ?? 12
                              : item.quantity;
                      return (
                        <div key={item.cartKey} className="rounded-lg border border-slate-200 p-3 space-y-2.5 text-xs">
                          <div className="flex items-start justify-between gap-2">
                            <div className="flex items-center gap-2.5 min-w-0">
                              {item.imageUrl && (
                                <img
                                  src={item.imageUrl}
                                  alt={item.name}
                                  className="h-11 w-14 shrink-0 rounded border border-slate-200 object-cover"
                                />
                              )}
                              <div className="min-w-0">
                                <p className="font-semibold text-[#0F172A] truncate">{item.name}</p>
                                <p className="text-[11px] text-[#64748B]">
                                  {item.skuOrCode} • ₹{line.effectiveUnitRate} / {item.pricingUnit}
                                </p>
                              </div>
                            </div>
                            <button
                              type="button"
                              aria-label="Remove item"
                              onClick={() => removeItem(item.cartKey)}
                              className="rounded p-1 text-slate-400 hover:bg-red-50 hover:text-red-600"
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </div>

                          <div className="grid grid-cols-2 gap-2.5 rounded bg-slate-50 p-2.5 sm:grid-cols-3 sm:items-end sm:gap-2 sm:p-2">
                            <div className="order-1">
                              <label className="text-[10px] text-[#64748B]">Unit</label>
                              <select
                                value={item.pricingUnit}
                                onChange={(e) =>
                                  updateItem(item.cartKey, {
                                    pricingUnit: e.target.value as CartPricingUnit,
                                  })
                                }
                                className="h-9 w-full rounded border border-slate-200 bg-white px-2 text-xs sm:h-7 sm:px-1.5 sm:text-[11px]"
                              >
                                <option value="SQFT">Sq.ft.</option>
                                <option value="KG">Kg</option>
                                {item.itemKind === "PRODUCT" && <option value="STEP">Step Rate</option>}
                                {item.itemKind === "PRODUCT" && <option value="PIECE">Piece</option>}
                              </select>
                            </div>
                            <div className="order-3 col-span-2 sm:order-2 sm:col-span-1">
                              <label className="text-[10px] text-[#64748B]">
                                {item.pricingUnit === "KG"
                                  ? "Kg Needed"
                                  : item.pricingUnit === "SQFT"
                                    ? "Sq.ft. Needed"
                                    : item.pricingUnit === "STEP"
                                      ? "Steps Needed"
                                      : "Qty"}
                              </label>
                              <div className="flex items-center gap-1">
                                <button
                                  type="button"
                                  aria-label="Decrease cart quantity"
                                  onClick={() => {
                                    const stepDelta =
                                      item.pricingUnit === "PIECE" || item.pricingUnit === "STEP" ? 1 : 5;
                                    const next = Math.max(1, measureValue - stepDelta);
                                    if (item.pricingUnit === "KG") updateItem(item.cartKey, { weightKg: next });
                                    else if (item.pricingUnit === "SQFT") updateItem(item.cartKey, { areaSqft: next });
                                    else if (item.pricingUnit === "STEP") updateItem(item.cartKey, { steps: next });
                                    else updateItem(item.cartKey, { quantity: next });
                                  }}
                                  className="flex h-9 w-9 shrink-0 items-center justify-center rounded border bg-white sm:h-7 sm:w-6"
                                >
                                  <Minus className="h-3 w-3" />
                                </button>
                                <Input
                                  type="number"
                                  min="1"
                                  value={measureValue}
                                  onChange={(e) => {
                                    const val = Math.max(1, Number(e.target.value) || 1);
                                    if (item.pricingUnit === "KG") updateItem(item.cartKey, { weightKg: val });
                                    else if (item.pricingUnit === "SQFT") updateItem(item.cartKey, { areaSqft: val });
                                    else if (item.pricingUnit === "STEP") updateItem(item.cartKey, { steps: Math.round(val) });
                                    else updateItem(item.cartKey, { quantity: Math.round(val) });
                                  }}
                                  className="h-9 px-1 text-center text-base sm:h-7 sm:text-xs"
                                />
                                <button
                                  type="button"
                                  aria-label="Increase cart quantity"
                                  onClick={() => {
                                    const stepDelta =
                                      item.pricingUnit === "PIECE" || item.pricingUnit === "STEP" ? 1 : 5;
                                    const next = measureValue + stepDelta;
                                    if (item.pricingUnit === "KG") updateItem(item.cartKey, { weightKg: next });
                                    else if (item.pricingUnit === "SQFT") updateItem(item.cartKey, { areaSqft: next });
                                    else if (item.pricingUnit === "STEP") updateItem(item.cartKey, { steps: next });
                                    else updateItem(item.cartKey, { quantity: next });
                                  }}
                                  className="flex h-9 w-9 shrink-0 items-center justify-center rounded border bg-white sm:h-7 sm:w-6"
                                >
                                  <Plus className="h-3 w-3" />
                                </button>
                              </div>
                            </div>
                            <div className="order-2 text-right sm:order-3">
                              <p className="text-[10px] text-[#64748B]">{line.measureLabel}</p>
                              <p className="font-bold text-[#0F172A]">₹{line.lineTotal.toLocaleString("en-IN")}</p>
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>

                  {/* Summary & Payment Controls */}
                  <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-3 text-xs">
                    <div className="flex justify-between text-[#475569]">
                      <span>Subtotal</span>
                      <span>₹{subtotalAmount.toLocaleString("en-IN")}</span>
                    </div>
                    <div className="flex justify-between text-[#475569]">
                      <span>Estimated GST (18%)</span>
                      <span>₹{gstAmount.toLocaleString("en-IN")}</span>
                    </div>
                    <label className="flex items-center gap-2 text-[#475569]">
                      <input
                        type="checkbox"
                        checked={interStateIgst}
                        onChange={(e) => setInterStateIgst(e.target.checked)}
                      />
                      Inter-state billing (IGST instead of CGST + SGST)
                    </label>
                    <div className="flex justify-between border-t border-slate-200 pt-2 text-base font-bold text-[#0F172A]">
                      <span>Grand Total</span>
                      <span>₹{totalAmount.toLocaleString("en-IN")}</span>
                    </div>

                    <div className="space-y-2 pt-1">
                      <Label className="text-[11px] font-semibold text-[#0F172A]">Payment Method</Label>
                      <div className="grid grid-cols-2 gap-2">
                        <button
                          type="button"
                          onClick={() => setPaymentWay("ONLINE")}
                          className={`flex items-start gap-2 rounded-lg border p-2.5 text-left transition-all ${
                            paymentWay === "ONLINE"
                              ? "border-[#F97316] bg-orange-50/70 ring-1 ring-[#F97316]"
                              : "border-slate-200 bg-white hover:bg-slate-50"
                          }`}
                        >
                          <CreditCard
                            className={`mt-0.5 h-4 w-4 shrink-0 ${
                              paymentWay === "ONLINE" ? "text-[#F97316]" : "text-slate-500"
                            }`}
                          />
                          <div>
                            <p className="font-semibold text-[#0F172A]">Pay Online</p>
                            <p className="text-[10px] text-[#64748B]">UPI, Card, NetBanking</p>
                          </div>
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setPaymentWay("COD");
                            if (user && items.length > 0 && !checkoutMut.isPending) {
                              checkoutMut.mutate({ way: "COD" });
                            }
                          }}
                          className={`flex items-start gap-2 rounded-lg border p-2.5 text-left transition-all ${
                            paymentWay === "COD"
                              ? "border-[#F97316] bg-orange-50/70 ring-1 ring-[#F97316]"
                              : "border-slate-200 bg-white hover:bg-slate-50"
                          }`}
                        >
                          <Banknote
                            className={`mt-0.5 h-4 w-4 shrink-0 ${
                              paymentWay === "COD" ? "text-[#F97316]" : "text-slate-500"
                            }`}
                          />
                          <div>
                            <p className="font-semibold text-[#0F172A]">Cash on Delivery</p>
                            <p className="text-[10px] text-[#64748B]">
                              {user ? "Click to book COD now" : "Pay cash at delivery"}
                            </p>
                          </div>
                        </button>
                      </div>
                    </div>

                    {paymentWay === "ONLINE" ? (
                      <div className="space-y-3 pt-1">
                        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                          <div className="space-y-1">
                            <Label className="text-[11px]">Online Payment Option</Label>
                            <select
                              value={onlineMethod}
                              onChange={(e) =>
                                setOnlineMethod(
                                  e.target.value as
                                    | "RAZORPAY_UPI"
                                    | "RAZORPAY_CARD"
                                    | "RAZORPAY_NETBANKING"
                                    | "BANK_TRANSFER"
                                )
                              }
                              className="h-9 w-full rounded border border-slate-200 bg-white px-2 text-xs sm:h-8"
                            >
                              <option value="RAZORPAY_UPI">Google Pay (UPI)</option>
                              <option value="RAZORPAY_CARD">Debit / Credit Card</option>
                              <option value="RAZORPAY_NETBANKING">NetBanking</option>
                              <option value="BANK_TRANSFER">Bank NEFT / IMPS</option>
                            </select>
                          </div>
                          <div className="space-y-1">
                            <Label className="text-[11px]">Payment Schedule</Label>
                            <select
                              value={paymentType}
                              onChange={(e) => setPaymentType(e.target.value as "FULL" | "ADVANCE")}
                              className="h-9 w-full rounded border border-slate-200 bg-white px-2 text-xs sm:h-8"
                            >
                              <option value="FULL">100% Full Payment</option>
                              <option value="ADVANCE">50% Advance Deposit</option>
                            </select>
                          </div>
                        </div>

                        {onlineMethod === "RAZORPAY_UPI" && (
                          <UpiPaymentPanel
                            amount={payableAmount}
                            note={
                              items.length === 1
                                ? `${items[0].skuOrCode} ${items[0].name}`
                                : `Sree Selvan Industries ${items.length} items`
                            }
                            utrRef={upiUtrRef}
                            onUtrRefChange={setUpiUtrRef}
                          />
                        )}
                      </div>
                    ) : (
                      <div className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-[11px] text-amber-950">
                        <strong>Cash on Delivery (COD):</strong> No upfront payment charged now. Pay{" "}
                        <strong>₹{totalAmount.toLocaleString("en-IN")}</strong> in cash when delivered.
                      </div>
                    )}

                    <Input
                      value={customerNotes}
                      onChange={(e) => setCustomerNotes(e.target.value)}
                      placeholder="Site delivery instructions or custom fabrication notes..."
                      className="h-9 bg-white text-base sm:h-8 sm:text-xs"
                    />
                  </div>

                  {/* Checkout Auth / Submit */}
                  {user ? (
                    <div className="space-y-2">
                      {errorMsg && (
                        <div className="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-800" role="alert">
                          {errorMsg}
                        </div>
                      )}
                      <Button
                        size="lg"
                        className="h-auto min-h-[44px] w-full gap-2 whitespace-normal bg-[#F97316] py-2.5 text-center leading-snug hover:bg-[#EA580C]"
                        disabled={checkoutMut.isPending}
                        onClick={() => checkoutMut.mutate({ way: paymentWay })}
                      >
                        {checkoutMut.isPending ? (
                          <Loader2 className="h-4 w-4 animate-spin" />
                        ) : paymentWay === "COD" ? (
                          <Banknote className="h-4 w-4" />
                        ) : (
                          <CreditCard className="h-4 w-4" />
                        )}
                        {checkoutMut.isPending
                          ? "Placing Order..."
                          : paymentWay === "COD"
                            ? `Place Cash on Delivery Order (₹${totalAmount.toLocaleString("en-IN")})`
                            : `Confirm Order & Pay Online ₹${payableAmount.toLocaleString("en-IN")}`}
                      </Button>
                      <div className="flex items-center justify-between text-[11px] text-[#64748B]">
                        <span>Signed in as <strong>{user.fullName}</strong></span>
                        <button
                          type="button"
                          onClick={() => {
                            setErrorMsg(null);
                            void logout();
                          }}
                          className="font-medium text-[#2563EB] hover:underline"
                        >
                          Switch / Sign Out Account
                        </button>
                      </div>
                    </div>
                  ) : (
                    <form
                      onSubmit={handleAuthAndCheckout}
                      className="rounded-xl border border-orange-200 bg-orange-50/70 p-4 space-y-3 text-xs"
                    >
                      <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
                        <p className="font-semibold text-[#0F172A]">
                          {paymentWay === "COD"
                            ? "Sign in or Register to Book Cash on Delivery"
                            : "Sign in or Create Customer Account to Pay"}
                        </p>
                        <div className="flex gap-1">
                          <Button
                            type="button"
                            size="sm"
                            variant={authTab === "register" ? "default" : "outline"}
                            className="h-7 px-2 text-[11px]"
                            onClick={() => setAuthTab("register")}
                          >
                            New Customer
                          </Button>
                          <Button
                            type="button"
                            size="sm"
                            variant={authTab === "login" ? "default" : "outline"}
                            className="h-7 px-2 text-[11px]"
                            onClick={() => {
                              setAuthTab("login");
                              if (!loginId && (regPhone || regEmail)) {
                                setLoginId(regPhone || regEmail);
                              }
                            }}
                          >
                            Sign In
                          </Button>
                        </div>
                      </div>

                        {authTab === "register" ? (
                          <div className="space-y-2">
                            {paymentWay === "COD" && (
                              <p className="text-[11px] text-orange-900">
                                Completing registration or sign-in immediately books your Cash on Delivery order across Orders, Production, Invoices, Payments &amp; Deliveries.
                              </p>
                            )}
                            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                          <Input
                            placeholder="Full Name"
                            value={regName}
                            onChange={(e) => setRegName(e.target.value)}
                            required
                            className="bg-white"
                          />
                          <Input
                            placeholder="10-digit Mobile"
                            value={regPhone}
                            onChange={(e) => setRegPhone(e.target.value)}
                            required
                            className="bg-white"
                          />
                          <Input
                            placeholder="Email (optional)"
                            value={regEmail}
                            onChange={(e) => setRegEmail(e.target.value)}
                            className="bg-white"
                          />
                          <Input
                            placeholder="City"
                            value={regCity}
                            onChange={(e) => setRegCity(e.target.value)}
                            className="bg-white"
                          />
                          <Input
                            type="password"
                            placeholder="Password (min 8 chars)"
                            value={regPassword}
                            onChange={(e) => setRegPassword(e.target.value)}
                            minLength={8}
                            required
                            className="bg-white sm:col-span-2"
                          />
                            </div>
                          </div>
                      ) : (
                        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                          <Input
                            placeholder="Mobile or Email"
                            value={loginId}
                            onChange={(e) => setLoginId(e.target.value)}
                            required
                            className="bg-white"
                          />
                          <Input
                            type="password"
                            placeholder="Password"
                            value={loginPassword}
                            onChange={(e) => setLoginPassword(e.target.value)}
                            required
                            className="bg-white"
                          />
                        </div>
                      )}

                      {errorMsg && (
                        <div className="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-800" role="alert">
                          {errorMsg}
                        </div>
                      )}

                      <Button
                        type="submit"
                        size="lg"
                        className="h-auto min-h-[44px] w-full gap-2 whitespace-normal bg-[#F97316] py-2.5 text-center leading-snug hover:bg-[#EA580C]"
                        disabled={authBusy || checkoutMut.isPending}
                      >
                        {authBusy || checkoutMut.isPending ? (
                          <Loader2 className="h-4 w-4 animate-spin" />
                        ) : paymentWay === "COD" ? (
                          <Banknote className="h-4 w-4" />
                        ) : (
                          <CreditCard className="h-4 w-4" />
                        )}
                        {authBusy || checkoutMut.isPending
                          ? "Placing Order..."
                          : paymentWay === "COD"
                            ? `${authTab === "register" ? "Register & Place COD Order" : "Sign In & Place COD Order"} (₹${totalAmount.toLocaleString("en-IN")})`
                            : `${authTab === "register" ? "Register & Pay Online" : "Sign In & Pay Online"} ₹${payableAmount.toLocaleString("en-IN")}`}
                      </Button>
                    </form>
                  )}
                </>
              )}
            </div>
          </aside>
        </div>
      )}
    </>
  );
}
