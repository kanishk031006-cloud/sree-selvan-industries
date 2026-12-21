import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CheckCircle2, Plus, ShoppingCart } from "lucide-react";
import { inventoryApi, purchasesApi, suppliersApi } from "@shared/api/phase3Api";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";

export function PurchasesPage() {
  const queryClient = useQueryClient();
  const [showCreate, setShowCreate] = useState(false);

  const [supplierId, setSupplierId] = useState("");
  const [materialId, setMaterialId] = useState("");
  const [orderedQty, setOrderedQty] = useState("100");
  const [unitRate, setUnitRate] = useState("72");

  const ordersQuery = useQuery({
    queryKey: ["purchase-orders"],
    queryFn: () => purchasesApi.listOrders({ page: 0, size: 25 }),
  });

  const suppliersQuery = useQuery({
    queryKey: ["po-suppliers"],
    queryFn: () => suppliersApi.list({ page: 0, size: 50 }),
    enabled: showCreate,
  });

  const materialsQuery = useQuery({
    queryKey: ["po-materials"],
    queryFn: () => inventoryApi.listMaterials({ page: 0, size: 50 }),
    enabled: showCreate,
  });

  const createPoMutation = useMutation({
    mutationFn: () =>
      purchasesApi.createOrder({
        supplierId,
        items: [
          {
            materialId,
            orderedQty: Number(orderedQty),
            unitRate: Number(unitRate),
            gstPercent: 18,
          },
        ],
      }),
    onSuccess: () => {
      setShowCreate(false);
      void queryClient.invalidateQueries({ queryKey: ["purchase-orders"] });
    },
  });

  const receiveAllMutation = useMutation({
    mutationFn: ({ poId, items }: { poId: string; items: { purchaseOrderItemId: string; receivedQty: number }[] }) =>
      purchasesApi.recordReceipt(poId, { remarks: "Full receipt via portal", items }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["purchase-orders"] });
      void queryClient.invalidateQueries({ queryKey: ["materials"] });
      void queryClient.invalidateQueries({ queryKey: ["suppliers"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Purchase Orders & Goods Receipts"
        description="Raise supplier purchase orders, record goods receipts (GRN) into inventory, and track payments."
        actions={
          <Button size="sm" onClick={() => setShowCreate((v) => !v)}>
            <Plus className="mr-1.5 h-4 w-4" />
            {showCreate ? "Close Form" : "New Purchase Order"}
          </Button>
        }
      />

      {showCreate && (
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-base">Create Purchase Order</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createPoMutation.mutate();
              }}
              className="grid grid-cols-1 gap-4 sm:grid-cols-4"
            >
              <div className="space-y-1.5 sm:col-span-2">
                <Label htmlFor="poSupplier">Supplier</Label>
                <select
                  id="poSupplier"
                  value={supplierId}
                  onChange={(e) => setSupplierId(e.target.value)}
                  required
                  className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                >
                  <option value="">Select supplier...</option>
                  {(suppliersQuery.data?.items ?? []).map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.companyName} ({s.supplierCode})
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1.5 sm:col-span-2">
                <Label htmlFor="poMaterial">Material</Label>
                <select
                  id="poMaterial"
                  value={materialId}
                  onChange={(e) => setMaterialId(e.target.value)}
                  required
                  className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                >
                  <option value="">Select material...</option>
                  {(materialsQuery.data?.items ?? []).map((m) => (
                    <option key={m.id} value={m.id}>
                      {m.name} ({m.materialCode})
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="poQty">Ordered Qty</Label>
                <Input id="poQty" type="number" step="0.01" value={orderedQty} onChange={(e) => setOrderedQty(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="poRate">Unit Rate (₹)</Label>
                <Input id="poRate" type="number" step="0.01" value={unitRate} onChange={(e) => setUnitRate(e.target.value)} required />
              </div>
              <div className="flex items-end sm:col-span-2">
                <Button type="submit" disabled={createPoMutation.isPending}>
                  Create PO
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <ShoppingCart className="h-4 w-4 text-[#2563EB]" />
            Purchase Orders ({ordersQuery.data?.totalElements ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent>
          {ordersQuery.isError ? (
            <p className="text-sm text-[#DC2626]">Sign in to view purchase orders.</p>
          ) : (
            <div className="divide-y divide-[#E2E8F0]">
              {(ordersQuery.data?.items ?? []).map((po) => {
                const pendingItems = po.items
                  .map((i) => ({
                    purchaseOrderItemId: i.id,
                    receivedQty: Number((i.orderedQty - i.receivedQty).toFixed(4)),
                  }))
                  .filter((i) => i.receivedQty > 0);

                return (
                  <div key={po.id} className="flex flex-wrap items-center justify-between gap-4 py-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-medium text-[#0F172A]">{po.poNumber}</span>
                        <Badge variant="default">{po.status}</Badge>
                      </div>
                      <p className="text-xs text-[#64748B]">
                        {po.supplierName} • Total: ₹{po.totalAmount.toFixed(2)} • {po.items.length} item(s)
                      </p>
                    </div>
                    {pendingItems.length > 0 && po.status !== "CANCELLED" && (
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={receiveAllMutation.isPending}
                        onClick={() => receiveAllMutation.mutate({ poId: po.id, items: pendingItems })}
                      >
                        <CheckCircle2 className="mr-1.5 h-3.5 w-3.5" />
                        Receive All (GRN)
                      </Button>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
