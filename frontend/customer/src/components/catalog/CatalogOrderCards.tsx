import { useState } from "react";
import { Link } from "react-router-dom";
import { Banknote, Check, CreditCard, Minus, Package, Plus, ShoppingCart } from "lucide-react";
import {
  computeCartLine,
  type CartItem,
  type CartPricingUnit,
  useCart,
} from "@/contexts/CartContext";
import { launchGPay } from "@/utils/upiPayment";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { cn } from "@shared/utils/cn";
import type { ProductSummary, PublicRawMaterial } from "@shared/types/api";

interface QuantitativeConfiguratorProps {
  draft: CartItem;
  onChange: (next: CartItem) => void;
  onAddToCart: () => void;
  onBuyNow: () => void;
  onPayCod: () => void;
  justAdded: boolean;
  detailsLink?: string;
}

/**
 * Shared quantitative adjuster (By Kg / By Sq.ft. / By Piece) with live line-total preview
 * and Add-to-Cart / Instant Pay actions.
 */
function QuantitativeOrderControls({
  draft,
  onChange,
  onAddToCart,
  onBuyNow,
  onPayCod,
  justAdded,
  detailsLink,
}: QuantitativeConfiguratorProps) {
  const computed = computeCartLine(draft);

  const setUnit = (unit: CartPricingUnit) => {
    onChange({ ...draft, pricingUnit: unit });
  };

  const adjustMeasure = (delta: number) => {
    if (draft.pricingUnit === "KG") {
      const next = Math.max(1, Number((draft.weightKg + delta).toFixed(1)));
      onChange({ ...draft, weightKg: next });
    } else if (draft.pricingUnit === "SQFT") {
      const next = Math.max(1, Number((draft.areaSqft + delta).toFixed(1)));
      onChange({ ...draft, areaSqft: next });
    } else if (draft.pricingUnit === "STEP") {
      const next = Math.max(1, Math.round((draft.steps ?? 12) + delta));
      onChange({ ...draft, steps: next });
    } else {
      const next = Math.max(1, Math.round(draft.quantity + delta));
      onChange({ ...draft, quantity: next });
    }
  };

  const currentMeasure =
    draft.pricingUnit === "KG"
      ? draft.weightKg
      : draft.pricingUnit === "SQFT"
        ? draft.areaSqft
        : draft.pricingUnit === "STEP"
          ? draft.steps ?? 12
          : draft.quantity;

  const stepAmount = draft.pricingUnit === "PIECE" || draft.pricingUnit === "STEP" ? 1 : 5;

  return (
    <div className="space-y-2.5 rounded-lg border border-slate-200 bg-slate-50/80 p-2.5 text-xs">
      <div className="flex flex-wrap items-center justify-between gap-1.5">
        <span className="font-medium text-[#334155]">Order Unit</span>
        <div className="inline-flex flex-wrap rounded-md border border-slate-200 bg-white p-0.5">
          <button
            type="button"
            onClick={() => setUnit("SQFT")}
            className={`rounded px-2 py-1 text-[11px] font-medium transition-colors sm:py-0.5 ${
              draft.pricingUnit === "SQFT"
                ? "bg-[#F97316] text-white"
                : "text-[#475569] hover:bg-slate-100"
            }`}
          >
            Sq.ft.
          </button>
          <button
            type="button"
            onClick={() => setUnit("KG")}
            className={`rounded px-2 py-1 text-[11px] font-medium transition-colors sm:py-0.5 ${
              draft.pricingUnit === "KG"
                ? "bg-[#F97316] text-white"
                : "text-[#475569] hover:bg-slate-100"
            }`}
          >
            Kg
          </button>
          {draft.itemKind === "PRODUCT" && (
            <>
              <button
                type="button"
                onClick={() => setUnit("STEP")}
                className={`rounded px-2 py-1 text-[11px] font-medium transition-colors sm:py-0.5 ${
                  draft.pricingUnit === "STEP"
                    ? "bg-[#F97316] text-white"
                    : "text-[#475569] hover:bg-slate-100"
                }`}
              >
                Step
              </button>
              <button
                type="button"
                onClick={() => setUnit("PIECE")}
                className={`rounded px-2 py-1 text-[11px] font-medium transition-colors sm:py-0.5 ${
                  draft.pricingUnit === "PIECE"
                    ? "bg-[#F97316] text-white"
                    : "text-[#475569] hover:bg-slate-100"
                }`}
              >
                Piece
              </button>
            </>
          )}
        </div>
      </div>

      {/* Dimension helper when Sq.ft. is selected */}
      {draft.pricingUnit === "SQFT" && (
        <div className="grid grid-cols-2 gap-1.5">
          <div>
            <label className="text-[10px] text-[#64748B]">Width (ft)</label>
            <Input
              type="number"
              min="0.5"
              step="0.5"
              value={draft.widthFt}
              onChange={(e) => {
                const w = Math.max(0.5, Number(e.target.value) || 0.5);
                onChange({
                  ...draft,
                  widthFt: w,
                  areaSqft: Number((w * draft.heightFt).toFixed(2)),
                });
              }}
              className="h-9 bg-white px-2 text-base sm:h-7 sm:text-xs"
            />
          </div>
          <div>
            <label className="text-[10px] text-[#64748B]">Height (ft)</label>
            <Input
              type="number"
              min="0.5"
              step="0.5"
              value={draft.heightFt}
              onChange={(e) => {
                const h = Math.max(0.5, Number(e.target.value) || 0.5);
                onChange({
                  ...draft,
                  heightFt: h,
                  areaSqft: Number((draft.widthFt * h).toFixed(2)),
                });
              }}
              className="h-9 bg-white px-2 text-base sm:h-7 sm:text-xs"
            />
          </div>
        </div>
      )}

      {/* Quantitative Measure & Units Stepper */}
      <div className="grid grid-cols-2 gap-2">
        <div>
          <label className="text-[10px] text-[#64748B]">
            Need (
            {draft.pricingUnit === "KG"
              ? "Kg"
              : draft.pricingUnit === "SQFT"
                ? "Total Sq.ft."
                : draft.pricingUnit === "STEP"
                  ? "Steps"
                  : "Quantity"}
            )
          </label>
          <div className="mt-0.5 flex items-center gap-1">
            <button
              type="button"
              aria-label="Decrease quantity"
              onClick={() => adjustMeasure(-stepAmount)}
              className="flex h-9 w-8 shrink-0 items-center justify-center rounded border border-slate-200 bg-white text-[#334155] hover:bg-slate-100 sm:h-7 sm:w-7"
            >
              <Minus className="h-3 w-3" />
            </button>
            <Input
              type="number"
              min="1"
              step="1"
              value={currentMeasure}
              onChange={(e) => {
                const val = Math.max(1, Number(e.target.value) || 1);
                if (draft.pricingUnit === "KG") {
                  onChange({ ...draft, weightKg: val });
                } else if (draft.pricingUnit === "SQFT") {
                  onChange({ ...draft, areaSqft: val });
                } else if (draft.pricingUnit === "STEP") {
                  onChange({ ...draft, steps: Math.round(val) });
                } else {
                  onChange({ ...draft, quantity: Math.round(val) });
                }
              }}
              className="h-9 bg-white px-1.5 text-center text-base font-semibold sm:h-7 sm:text-xs"
            />
            <button
              type="button"
              aria-label="Increase quantity"
              onClick={() => adjustMeasure(stepAmount)}
              className="flex h-9 w-8 shrink-0 items-center justify-center rounded border border-slate-200 bg-white text-[#334155] hover:bg-slate-100 sm:h-7 sm:w-7"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>

        <div>
          <label className="text-[10px] text-[#64748B]">Sets / Units</label>
          <div className="mt-0.5 flex items-center gap-1">
            <button
              type="button"
              aria-label="Decrease sets"
              onClick={() => onChange({ ...draft, quantity: Math.max(1, draft.quantity - 1) })}
              className="flex h-9 w-8 shrink-0 items-center justify-center rounded border border-slate-200 bg-white text-[#334155] hover:bg-slate-100 sm:h-7 sm:w-7"
            >
              <Minus className="h-3 w-3" />
            </button>
            <Input
              type="number"
              min="1"
              value={draft.quantity}
              onChange={(e) =>
                onChange({ ...draft, quantity: Math.max(1, Math.round(Number(e.target.value) || 1)) })
              }
              className="h-9 bg-white px-1.5 text-center text-base font-semibold sm:h-7 sm:text-xs"
            />
            <button
              type="button"
              aria-label="Increase sets"
              onClick={() => onChange({ ...draft, quantity: draft.quantity + 1 })}
              className="flex h-9 w-8 shrink-0 items-center justify-center rounded border border-slate-200 bg-white text-[#334155] hover:bg-slate-100 sm:h-7 sm:w-7"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>
      </div>

      <div className="flex items-center justify-between border-t border-slate-200 pt-2">
        <div>
          <p className="text-[11px] text-[#64748B]">
            {computed.measureLabel} × ₹{computed.effectiveUnitRate}
          </p>
          <p className="text-sm font-bold text-[#0F172A]">
            ₹{computed.lineTotal.toLocaleString("en-IN")}{" "}
            <span className="text-[10px] font-normal text-[#64748B]">(incl. {draft.gstRatePercent}% GST)</span>
          </p>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-1.5 pt-0.5 sm:flex sm:flex-wrap">
        {detailsLink && (
          <Link to={detailsLink} className="w-full sm:w-auto">
            <Button size="sm" variant="outline" className="h-9 w-full px-2.5 text-xs sm:h-8 sm:w-auto">
              Specs
            </Button>
          </Link>
        )}
        <Button
          size="sm"
          variant={justAdded ? "outline" : "default"}
          className={cn(
            "h-9 px-2.5 text-xs sm:h-8 sm:flex-1",
            !detailsLink && "col-span-2"
          )}
          onClick={onAddToCart}
        >
          {justAdded ? <Check className="mr-1 h-3.5 w-3.5 text-emerald-600" /> : <ShoppingCart className="mr-1 h-3.5 w-3.5" />}
          {justAdded ? "Added" : "Add to Cart"}
        </Button>
        <Button
          size="sm"
          variant="secondary"
          className="h-9 px-2.5 text-xs sm:h-8"
          title="Pay online with Google Pay"
          onClick={onBuyNow}
        >
          <CreditCard className="mr-1 h-3.5 w-3.5" />
          Pay Online
        </Button>
        <Button
          size="sm"
          variant="outline"
          className="h-9 border-orange-300 bg-orange-50 px-2.5 text-xs text-orange-800 hover:bg-orange-100 sm:h-8"
          title="Book immediately with Cash on Delivery"
          onClick={onPayCod}
        >
          <Banknote className="mr-1 h-3.5 w-3.5" />
          Pay COD
        </Button>
      </div>
    </div>
  );
}

function buildInitialProductDraft(p: ProductSummary): CartItem {
  const defW = p.defaultWidthFt && p.defaultWidthFt > 0 ? p.defaultWidthFt : 6;
  const defH = p.defaultHeightFt && p.defaultHeightFt > 0 ? p.defaultHeightFt : 4;
  const defArea = Number((defW * defH).toFixed(2));
  const defWeight = p.estimatedWeightKg && p.estimatedWeightKg > 0 ? p.estimatedWeightKg : 25;
  const unitLower = (p.priceUnit ?? "").toLowerCase();
  const initialUnit: CartPricingUnit = unitLower.includes("step")
    ? "STEP"
    : p.pricingMethod === "MATERIAL_BASED" || unitLower === "kg"
      ? "KG"
      : p.pricePerSqft && p.pricePerSqft > 0
        ? "SQFT"
        : "PIECE";

  return {
    cartKey: `PRODUCT:${p.id}`,
    itemKind: "PRODUCT",
    productId: p.id,
    skuOrCode: p.sku,
    name: p.name,
    imageUrl: p.primaryImageUrl,
    materialType: p.materialType ?? "MS / SS",
    pricingUnit: initialUnit,
    weightKg: defWeight,
    widthFt: defW,
    heightFt: defH,
    areaSqft: defArea,
    steps: 12,
    quantity: 1,
    ratePerKg: p.pricePerKg ?? 115,
    ratePerSqft: p.pricePerSqft ?? p.sellingPrice ?? 280,
    sellingPrice: p.sellingPrice ?? p.pricePerSqft ?? 280,
    gstRatePercent: p.gstRatePercent ?? 18,
  };
}

function buildInitialRawMaterialDraft(m: PublicRawMaterial): CartItem {
  const unit: CartPricingUnit = m.unitOfMeasure === "SQFT" ? "SQFT" : "KG";
  return {
    cartKey: `RAW:${m.id}`,
    itemKind: "RAW_MATERIAL",
    materialId: m.id,
    skuOrCode: m.materialCode,
    name: m.name,
    imageUrl: m.imageUrl,
    materialType: m.materialFamily ?? m.categoryName,
    pricingUnit: unit,
    weightKg: 25,
    widthFt: 8,
    heightFt: 4,
    areaSqft: 32,
    quantity: 1,
    ratePerKg: m.sellingRate,
    ratePerSqft: m.sellingRate,
    sellingPrice: m.sellingRate,
    gstRatePercent: 18,
  };
}

export function CatalogProductCard({ product }: { product: ProductSummary }) {
  const { addOrReplaceItem, openCheckoutWithWay, requestCashOnDeliveryCheckout } = useCart();
  const [draft, setDraft] = useState<CartItem>(() => buildInitialProductDraft(product));
  const [justAdded, setJustAdded] = useState(false);

  const handleAdd = () => {
    addOrReplaceItem(draft);
    setJustAdded(true);
    setTimeout(() => setJustAdded(false), 1600);
  };

  const handleBuyNow = () => {
    openCheckoutWithWay(draft, "ONLINE");
    const { lineTotal } = computeCartLine(draft);
    launchGPay({ amount: lineTotal, note: `${draft.skuOrCode} ${draft.name}` });
  };

  const handlePayCod = () => {
    requestCashOnDeliveryCheckout(draft);
  };

  return (
    <Card className="flex flex-col justify-between overflow-hidden border-[#E2E8F0]">
      {product.primaryImageUrl && (
        <div className="h-44 w-full overflow-hidden bg-slate-100">
          <img
            src={product.primaryImageUrl}
            alt={product.name}
            className="h-full w-full object-cover transition-transform duration-300 hover:scale-105"
          />
        </div>
      )}
      <CardHeader className="pb-2">
        <div className="flex flex-wrap items-center justify-between gap-1.5">
          <Badge variant="neutral">{product.categoryName}</Badge>
          <Badge variant="default">{product.catalogGroup ?? product.pricingMethod}</Badge>
        </div>
        <CardTitle className="mt-2 flex items-center gap-2 text-lg">
          <Package className="h-4 w-4 shrink-0 text-[#2563EB]" />
          <span className="truncate">{product.name}</span>
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-3">
        <p className="line-clamp-2 text-xs text-[#64748B]">
          {product.shortDescription || "Customizable steel fabrication item."}
        </p>
        <div className="grid grid-cols-2 gap-1.5 rounded-lg bg-slate-50 p-2 text-[11px]">
          <div>
            <span className="text-[#64748B]">Material:</span>{" "}
            <strong className="text-[#0F172A]">{product.materialType ?? "MS / SS"}</strong>
          </div>
          <div>
            <span className="text-[#64748B]">Size:</span>{" "}
            <strong className="text-[#0F172A]">{product.sizeSpec ?? "Custom"}</strong>
          </div>
          <div>
            <span className="text-[#64748B]">Rate / Kg:</span>{" "}
            <strong className="text-[#0F172A]">₹{product.pricePerKg ?? 0}/Kg</strong>
          </div>
          <div>
            <span className="text-[#64748B]">Selling Rate:</span>{" "}
            <strong className="text-[#F97316]">
              ₹{product.sellingPrice ?? product.pricePerSqft ?? 0} / {product.priceUnit ?? "Sq.ft."}
            </strong>
          </div>
        </div>
        <div className="flex items-center justify-between text-[11px] font-mono text-[#64748B]">
          <span>{product.sku}</span>
          <span>Stock: {product.stockQuantity ?? 0}</span>
        </div>

        <QuantitativeOrderControls
          draft={draft}
          onChange={setDraft}
          onAddToCart={handleAdd}
          onBuyNow={handleBuyNow}
          onPayCod={handlePayCod}
          justAdded={justAdded}
          detailsLink={`/products/${product.id}`}
        />
      </CardContent>
    </Card>
  );
}

export function CatalogRawMaterialCard({ material }: { material: PublicRawMaterial }) {
  const { addOrReplaceItem, openCheckoutWithWay, requestCashOnDeliveryCheckout } = useCart();
  const [draft, setDraft] = useState<CartItem>(() => buildInitialRawMaterialDraft(material));
  const [justAdded, setJustAdded] = useState(false);

  const handleAdd = () => {
    addOrReplaceItem(draft);
    setJustAdded(true);
    setTimeout(() => setJustAdded(false), 1600);
  };

  const handleBuyNow = () => {
    openCheckoutWithWay(draft, "ONLINE");
    const { lineTotal } = computeCartLine(draft);
    launchGPay({ amount: lineTotal, note: `${draft.skuOrCode} ${draft.name}` });
  };

  const handlePayCod = () => {
    requestCashOnDeliveryCheckout(draft);
  };

  return (
    <Card className="flex flex-col justify-between overflow-hidden border-[#E2E8F0]">
      <div className="h-40 w-full overflow-hidden bg-slate-100">
        <img src={material.imageUrl} alt={material.name} className="h-full w-full object-cover" />
      </div>
      <CardHeader className="pb-2">
        <div className="flex items-center justify-between gap-2">
          <Badge variant="neutral">{material.materialFamily ?? material.categoryName}</Badge>
          <Badge variant={material.inStock ? "success" : "warning"}>
            {material.inStock ? "In Stock" : "Low Stock"}
          </Badge>
        </div>
        <CardTitle className="mt-1.5 text-base">{material.name}</CardTitle>
      </CardHeader>
      <CardContent className="space-y-3 text-xs">
        <p className="text-[#64748B]">{material.specification || material.grade || "Industrial Steel Section"}</p>
        <div className="flex items-center justify-between rounded bg-slate-50 px-2.5 py-2">
          <span className="font-mono text-[#475569]">{material.materialCode}</span>
          <span className="font-semibold text-[#F97316]">
            ₹{material.sellingRate} / {material.sellingUnit}
          </span>
        </div>
        <div className="flex items-center justify-between text-[#64748B]">
          <span>Thickness: {material.thicknessMm ? `${material.thicknessMm} mm` : "Standard"}</span>
          <span>Available: {material.availableStock} {material.unitOfMeasure}</span>
        </div>

        <QuantitativeOrderControls
          draft={draft}
          onChange={setDraft}
          onAddToCart={handleAdd}
          onBuyNow={handleBuyNow}
          onPayCod={handlePayCod}
          justAdded={justAdded}
        />
      </CardContent>
    </Card>
  );
}

export function ProductDetailOrderBox({ product }: { product: ProductSummary }) {
  const { addOrReplaceItem, openCheckoutWithWay, requestCashOnDeliveryCheckout } = useCart();
  const [draft, setDraft] = useState<CartItem>(() => buildInitialProductDraft(product));
  const [justAdded, setJustAdded] = useState(false);

  return (
    <div className="max-w-md space-y-2">
      <h3 className="text-sm font-semibold text-[#0F172A]">Configure Quantity (Kg or Sq.ft.) &amp; Order</h3>
      <QuantitativeOrderControls
        draft={draft}
        onChange={setDraft}
        onAddToCart={() => {
          addOrReplaceItem(draft);
          setJustAdded(true);
          setTimeout(() => setJustAdded(false), 1600);
        }}
        onBuyNow={() => {
          openCheckoutWithWay(draft, "ONLINE");
          const { lineTotal } = computeCartLine(draft);
          launchGPay({ amount: lineTotal, note: `${draft.skuOrCode} ${draft.name}` });
        }}
        onPayCod={() => {
          requestCashOnDeliveryCheckout(draft);
        }}
        justAdded={justAdded}
      />
    </div>
  );
}
