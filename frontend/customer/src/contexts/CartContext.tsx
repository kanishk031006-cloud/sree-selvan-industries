import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";

export type CartPricingUnit = "KG" | "SQFT" | "STEP" | "PIECE";

export interface CartItem {
  cartKey: string;
  itemKind: "PRODUCT" | "RAW_MATERIAL";
  productId?: string;
  materialId?: string;
  skuOrCode: string;
  name: string;
  imageUrl?: string | null;
  materialType?: string | null;
  pricingUnit: CartPricingUnit;
  weightKg: number;
  widthFt: number;
  heightFt: number;
  areaSqft: number;
  steps?: number;
  quantity: number;
  ratePerKg: number;
  ratePerSqft: number;
  sellingPrice: number;
  gstRatePercent: number;
}

export interface CartLineComputed {
  measureLabel: string;
  effectiveUnitRate: number;
  lineSubtotal: number;
  lineGst: number;
  lineTotal: number;
}

function round2(n: number): number {
  return Math.round((n + Number.EPSILON) * 100) / 100;
}

export function getEffectiveUnitRate(item: CartItem): number {
  if (item.pricingUnit === "KG") {
    return item.ratePerKg > 0 ? item.ratePerKg : item.sellingPrice;
  }
  if (item.pricingUnit === "SQFT") {
    return item.ratePerSqft > 0 ? item.ratePerSqft : item.sellingPrice;
  }
  return item.sellingPrice > 0 ? item.sellingPrice : item.ratePerSqft;
}

export function computeCartLine(item: CartItem): CartLineComputed {
  const rate = getEffectiveUnitRate(item);
  const qty = Math.max(1, item.quantity || 1);
  let subtotal = 0;
  let measureLabel = "";

  if (item.pricingUnit === "KG") {
    const kg = Math.max(0.5, item.weightKg || 1);
    subtotal = kg * qty * rate;
    measureLabel = `${round2(kg * qty)} Kg`;
  } else if (item.pricingUnit === "SQFT") {
    const area = Math.max(1, item.areaSqft || 1);
    subtotal = area * qty * rate;
    measureLabel = `${round2(area * qty)} Sq.ft.`;
  } else if (item.pricingUnit === "STEP") {
    const steps = Math.max(1, Math.round(item.steps || 12));
    subtotal = steps * qty * rate;
    measureLabel = `${steps * qty} Step(s)`;
  } else {
    subtotal = qty * rate;
    measureLabel = `${qty} Piece(s)`;
  }

  const lineSubtotal = round2(subtotal);
  const lineGst = round2(lineSubtotal * ((item.gstRatePercent || 18) / 100));
  const lineTotal = round2(lineSubtotal + lineGst);

  return {
    measureLabel,
    effectiveUnitRate: round2(rate),
    lineSubtotal,
    lineGst,
    lineTotal,
  };
}

export type CheckoutPaymentWay = "ONLINE" | "COD";

export interface PendingCheckoutAction {
  mode: CheckoutPaymentWay;
  ts: number;
}

interface CartContextValue {
  items: CartItem[];
  isOpen: boolean;
  setIsOpen: (open: boolean) => void;
  paymentWay: CheckoutPaymentWay;
  setPaymentWay: (way: CheckoutPaymentWay) => void;
  pendingAction: PendingCheckoutAction | null;
  clearPendingAction: () => void;
  openCheckoutWithWay: (item: CartItem, way?: CheckoutPaymentWay) => void;
  requestCashOnDeliveryCheckout: (item: CartItem) => void;
  addOrReplaceItem: (item: CartItem) => void;
  updateItem: (cartKey: string, patch: Partial<CartItem>) => void;
  removeItem: (cartKey: string) => void;
  clearCart: () => void;
  subtotalAmount: number;
  gstAmount: number;
  totalAmount: number;
  itemCount: number;
}

const STORAGE_KEY = "ssi_product_cart_v1";

const CartContext = createContext<CartContextValue | null>(null);

export function CartProvider({ children }: { children: React.ReactNode }) {
  const [items, setItems] = useState<CartItem[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return [];
      const parsed = JSON.parse(raw);
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  });
  const [isOpen, setIsOpen] = useState(false);
  const [paymentWay, setPaymentWay] = useState<CheckoutPaymentWay>("ONLINE");
  const [pendingAction, setPendingAction] = useState<PendingCheckoutAction | null>(null);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
    } catch {
      // Ignore storage quota errors cleanly
    }
  }, [items]);

  const addOrReplaceItem = useCallback((item: CartItem) => {
    setItems((prev) => {
      const idx = prev.findIndex((i) => i.cartKey === item.cartKey);
      if (idx >= 0) {
        const next = [...prev];
        next[idx] = item;
        return next;
      }
      return [...prev, item];
    });
  }, []);

  const updateItem = useCallback((cartKey: string, patch: Partial<CartItem>) => {
    setItems((prev) =>
      prev.map((item) => (item.cartKey === cartKey ? { ...item, ...patch } : item))
    );
  }, []);

  const removeItem = useCallback((cartKey: string) => {
    setItems((prev) => prev.filter((item) => item.cartKey !== cartKey));
  }, []);

  const clearCart = useCallback(() => {
    setItems([]);
  }, []);

  const clearPendingAction = useCallback(() => {
    setPendingAction(null);
  }, []);

  const openCheckoutWithWay = useCallback(
    (item: CartItem, way: CheckoutPaymentWay = "ONLINE") => {
      addOrReplaceItem(item);
      setPaymentWay(way);
      setPendingAction({ mode: way, ts: Date.now() });
      setIsOpen(true);
    },
    [addOrReplaceItem]
  );

  const requestCashOnDeliveryCheckout = useCallback(
    (item: CartItem) => {
      openCheckoutWithWay(item, "COD");
    },
    [openCheckoutWithWay]
  );

  const totals = useMemo(() => {
    let subtotalAmount = 0;
    let gstAmount = 0;
    let totalAmount = 0;
    for (const item of items) {
      const line = computeCartLine(item);
      subtotalAmount += line.lineSubtotal;
      gstAmount += line.lineGst;
      totalAmount += line.lineTotal;
    }
    return {
      subtotalAmount: round2(subtotalAmount),
      gstAmount: round2(gstAmount),
      totalAmount: round2(totalAmount),
      itemCount: items.length,
    };
  }, [items]);

  return (
    <CartContext.Provider
      value={{
        items,
        isOpen,
        setIsOpen,
        paymentWay,
        setPaymentWay,
        pendingAction,
        clearPendingAction,
        openCheckoutWithWay,
        requestCashOnDeliveryCheckout,
        addOrReplaceItem,
        updateItem,
        removeItem,
        clearCart,
        ...totals,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) {
    throw new Error("useCart must be used within a CartProvider");
  }
  return ctx;
}
