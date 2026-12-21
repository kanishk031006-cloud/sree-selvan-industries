import { useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { Edit3, Save, X } from "lucide-react";
import { inventoryApi, productsApi } from "@shared/api/phase3Api";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Input } from "@shared/components/ui/input";
import type { MaterialInventory, ProductSummary } from "@shared/types/api";

export function ProductCatalogAdminRow({
  product,
  onSaved,
}: {
  product: ProductSummary;
  onSaved: () => void;
}) {
  const [editing, setEditing] = useState(false);
  const [purchasePrice, setPurchasePrice] = useState(String(product.purchasePrice ?? 0));
  const [sellingPrice, setSellingPrice] = useState(String(product.sellingPrice ?? 0));
  const [pricePerKg, setPricePerKg] = useState(String(product.pricePerKg ?? 0));
  const [pricePerSqft, setPricePerSqft] = useState(String(product.pricePerSqft ?? 0));
  const [stockQuantity, setStockQuantity] = useState(String(product.stockQuantity ?? 0));

  const saveMutation = useMutation({
    mutationFn: () =>
      productsApi.update(product.id, {
        purchasePrice: Number(purchasePrice),
        sellingPrice: Number(sellingPrice),
        pricePerKg: Number(pricePerKg),
        pricePerSqft: Number(pricePerSqft),
        stockQuantity: Number(stockQuantity),
      }),
    onSuccess: () => {
      setEditing(false);
      onSaved();
    },
  });

  return (
    <div className="space-y-3 py-3">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3 min-w-0">
          {product.primaryImageUrl && (
            <img
              src={product.primaryImageUrl}
              alt={product.name}
              className="h-12 w-14 shrink-0 rounded-md border border-[#E2E8F0] object-cover"
            />
          )}
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-1.5">
              <p className="font-medium text-[#0F172A]">{product.name}</p>
              <Badge variant="neutral">{product.sku}</Badge>
              {product.catalogGroup && <Badge variant="default">{product.catalogGroup}</Badge>}
            </div>
            <p className="text-xs text-[#64748B]">
              {product.categoryName} • {product.materialType ?? "MS / SS"} •{" "}
              {product.sizeSpec ?? "Custom size"}
              {product.thicknessMm ? ` (${product.thicknessMm} mm)` : ""} • Stock: {product.stockQuantity ?? 0}
            </p>
            <p className="mt-0.5 text-xs text-[#334155]">
              Supplier Purchase: <strong>₹{product.purchasePrice ?? 0}</strong> • Owner Selling:{" "}
              <strong className="text-[#F97316]">
                ₹{product.sellingPrice ?? 0} / {product.priceUnit ?? "Unit"}
              </strong>{" "}
              • Dual Rates: <strong>₹{product.pricePerKg ?? 0}/Kg</strong> |{" "}
              <strong>₹{product.pricePerSqft ?? 0}/Sq.ft.</strong>
            </p>
          </div>
        </div>
        <div className="flex items-center gap-2">
          <Badge variant="neutral">{product.pricingMethod}</Badge>
          <Button
            size="sm"
            variant="outline"
            onClick={() => setEditing((v) => !v)}
          >
            {editing ? <X className="mr-1 h-3.5 w-3.5" /> : <Edit3 className="mr-1 h-3.5 w-3.5" />}
            {editing ? "Cancel" : "Edit Prices"}
          </Button>
        </div>
      </div>

      {editing && (
        <div className="grid grid-cols-2 gap-2 rounded-lg border border-[#E2E8F0] bg-[#F8FAFC] p-3 sm:grid-cols-6">
          <div>
            <p className="mb-1 text-[11px] font-medium text-[#475569]">Purchase ₹</p>
            <Input
              type="number"
              value={purchasePrice}
              onChange={(e) => setPurchasePrice(e.target.value)}
            />
          </div>
          <div>
            <p className="mb-1 text-[11px] font-medium text-[#475569]">Selling ₹</p>
            <Input
              type="number"
              value={sellingPrice}
              onChange={(e) => setSellingPrice(e.target.value)}
            />
          </div>
          <div>
            <p className="mb-1 text-[11px] font-medium text-[#475569]">Rate / Kg</p>
            <Input
              type="number"
              value={pricePerKg}
              onChange={(e) => setPricePerKg(e.target.value)}
            />
          </div>
          <div>
            <p className="mb-1 text-[11px] font-medium text-[#475569]">Rate / Sq.ft.</p>
            <Input
              type="number"
              value={pricePerSqft}
              onChange={(e) => setPricePerSqft(e.target.value)}
            />
          </div>
          <div>
            <p className="mb-1 text-[11px] font-medium text-[#475569]">Stock Qty</p>
            <Input
              type="number"
              value={stockQuantity}
              onChange={(e) => setStockQuantity(e.target.value)}
            />
          </div>
          <div className="flex items-end">
            <Button
              size="sm"
              className="w-full"
              disabled={saveMutation.isPending}
              onClick={() => saveMutation.mutate()}
            >
              <Save className="mr-1 h-3.5 w-3.5" />
              Save
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}

export function MaterialInventoryAdminRow({
  material,
  onAdjust,
  onSaved,
}: {
  material: MaterialInventory;
  onAdjust: (id: string, type: "ADJUSTMENT_IN" | "ADJUSTMENT_OUT", qty: number) => void;
  onSaved: () => void;
}) {
  const [editing, setEditing] = useState(false);
  const [purchaseRate, setPurchaseRate] = useState(String(material.lastPurchaseRate ?? 0));
  const [sellingRate, setSellingRate] = useState(String(material.sellingRate ?? 0));
  const [sellingUnit, setSellingUnit] = useState(material.sellingUnit ?? "Kg");

  const saveRatesMutation = useMutation({
    mutationFn: () =>
      inventoryApi.updateRates(material.id, {
        lastPurchaseRate: Number(purchaseRate),
        sellingRate: Number(sellingRate),
        sellingUnit,
      }),
    onSuccess: () => {
      setEditing(false);
      onSaved();
    },
  });

  return (
    <div className="space-y-3 py-3">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <span className="font-medium text-[#0F172A]">{material.name}</span>
            <Badge variant="neutral">{material.materialCode}</Badge>
            {material.materialFamily && <Badge variant="default">{material.materialFamily}</Badge>}
            {material.lowStock && <Badge variant="warning">Low Stock</Badge>}
          </div>
          <p className="text-xs text-[#64748B]">
            Available: <strong>{material.availableStock}</strong> {material.unitOfMeasure} • Reserved:{" "}
            {material.reservedStock} • Supplier Purchase: <strong>₹{material.lastPurchaseRate}</strong> • Owner
            Selling:{" "}
            <strong className="text-[#F97316]">
              ₹{material.sellingRate ?? material.lastPurchaseRate} / {material.sellingUnit ?? material.unitOfMeasure}
            </strong>
            {material.thicknessMm ? ` • ${material.thicknessMm} mm` : ""}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button size="sm" variant="outline" onClick={() => setEditing((v) => !v)}>
            {editing ? "Close" : "Edit Rates"}
          </Button>
          <Button size="sm" variant="outline" onClick={() => onAdjust(material.id, "ADJUSTMENT_IN", 10)}>
            +10
          </Button>
          <Button size="sm" variant="outline" onClick={() => onAdjust(material.id, "ADJUSTMENT_OUT", 10)}>
            -10
          </Button>
        </div>
      </div>

      {editing && (
        <div className="grid grid-cols-1 gap-2 rounded-lg border border-[#E2E8F0] bg-[#F8FAFC] p-3 sm:grid-cols-4">
          <div>
            <p className="mb-1 text-[11px] font-medium text-[#475569]">Supplier Purchase Rate (₹)</p>
            <Input type="number" value={purchaseRate} onChange={(e) => setPurchaseRate(e.target.value)} />
          </div>
          <div>
            <p className="mb-1 text-[11px] font-medium text-[#475569]">Owner Selling Rate (₹)</p>
            <Input type="number" value={sellingRate} onChange={(e) => setSellingRate(e.target.value)} />
          </div>
          <div>
            <p className="mb-1 text-[11px] font-medium text-[#475569]">Selling Unit</p>
            <Input value={sellingUnit} onChange={(e) => setSellingUnit(e.target.value)} placeholder="Kg / Sheet" />
          </div>
          <div className="flex items-end">
            <Button
              size="sm"
              className="w-full"
              disabled={saveRatesMutation.isPending}
              onClick={() => saveRatesMutation.mutate()}
            >
              <Save className="mr-1 h-3.5 w-3.5" />
              Update Rates
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}
