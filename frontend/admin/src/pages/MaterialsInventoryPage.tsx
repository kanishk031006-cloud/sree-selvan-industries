import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { AlertTriangle, Plus, Search, Warehouse } from "lucide-react";
import { inventoryApi } from "@shared/api/phase3Api";
import { MaterialInventoryAdminRow } from "@/components/catalog/CatalogAdminRows";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";

export function MaterialsInventoryPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [lowStockOnly, setLowStockOnly] = useState(false);
  const [showCreate, setShowCreate] = useState(false);

  const [catCode, setCatCode] = useState("");
  const [catName, setCatName] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [materialCode, setMaterialCode] = useState("");
  const [name, setName] = useState("");
  const [unitOfMeasure, setUnitOfMeasure] = useState<"KG" | "PIECE" | "METRE" | "SQFT" | "LITRE" | "BOX">("KG");
  const [minimumStock, setMinimumStock] = useState("50");
  const [initialStock, setInitialStock] = useState("100");

  const categoriesQuery = useQuery({
    queryKey: ["material-categories"],
    queryFn: () => inventoryApi.listCategories(),
  });

  const materialsQuery = useQuery({
    queryKey: ["materials", search, lowStockOnly],
    queryFn: () =>
      inventoryApi.listMaterials({
        search: search || undefined,
        lowStockOnly: lowStockOnly || undefined,
        page: 0,
        size: 30,
      }),
  });

  const transactionsQuery = useQuery({
    queryKey: ["stock-transactions"],
    queryFn: () => inventoryApi.listTransactions({ page: 0, size: 15 }),
  });

  const createCatMutation = useMutation({
    mutationFn: () => inventoryApi.createCategory({ code: catCode, name: catName }),
    onSuccess: (created) => {
      setCatCode("");
      setCatName("");
      setCategoryId(created.id);
      void queryClient.invalidateQueries({ queryKey: ["material-categories"] });
    },
  });

  const createMatMutation = useMutation({
    mutationFn: () =>
      inventoryApi.createMaterial({
        categoryId,
        materialCode,
        name,
        unitOfMeasure,
        minimumStock: Number(minimumStock) || 0,
        initialStock: Number(initialStock) || 0,
      }),
    onSuccess: () => {
      setShowCreate(false);
      setMaterialCode("");
      setName("");
      void queryClient.invalidateQueries({ queryKey: ["materials"] });
      void queryClient.invalidateQueries({ queryKey: ["stock-transactions"] });
    },
  });

  const adjustMutation = useMutation({
    mutationFn: ({ id, type, qty }: { id: string; type: "ADJUSTMENT_IN" | "ADJUSTMENT_OUT"; qty: number }) =>
      inventoryApi.applyTransaction(id, { transactionType: type, quantity: qty, remarks: "Quick adjustment" }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["materials"] });
      void queryClient.invalidateQueries({ queryKey: ["stock-transactions"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Raw Materials & Inventory Ledger"
        description="Real-time available, reserved, and consumed raw material stock with immutable ledger history."
        actions={
          <Button size="sm" onClick={() => setShowCreate((v) => !v)}>
            <Plus className="mr-1.5 h-4 w-4" />
            {showCreate ? "Close Form" : "Add Material"}
          </Button>
        }
      />

      {showCreate && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          <Card className="border-[#E2E8F0]">
            <CardHeader>
              <CardTitle className="text-base">New Material Category</CardTitle>
            </CardHeader>
            <CardContent>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  createCatMutation.mutate();
                }}
                className="space-y-3"
              >
                <Input value={catCode} onChange={(e) => setCatCode(e.target.value)} placeholder="Code (e.g. MS-PIPE)" required />
                <Input value={catName} onChange={(e) => setCatName(e.target.value)} placeholder="Name (e.g. MS Pipes)" required />
                {createCatMutation.isError && (
                  <p className="text-xs text-[#DC2626]">
                    {createCatMutation.error instanceof Error
                      ? createCatMutation.error.message
                      : "Sign in with Storekeeper, Admin, or Owner permissions to add categories."}
                  </p>
                )}
                <Button type="submit" size="sm" disabled={createCatMutation.isPending}>
                  Add Category
                </Button>
              </form>
            </CardContent>
          </Card>

          <Card className="border-[#E2E8F0] lg:col-span-2">
            <CardHeader>
              <CardTitle className="text-base">Add Raw Material</CardTitle>
            </CardHeader>
            <CardContent>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  createMatMutation.mutate();
                }}
                className="grid grid-cols-1 gap-4 sm:grid-cols-3"
              >
                <div className="space-y-1.5">
                  <Label htmlFor="matCat">Category</Label>
                  <select
                    id="matCat"
                    value={categoryId}
                    onChange={(e) => setCategoryId(e.target.value)}
                    required
                    className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                  >
                    <option value="">Select category...</option>
                    {(categoriesQuery.data ?? []).map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                  {categoriesQuery.isError && (
                    <p className="text-[11px] text-[#DC2626]">
                      Sign in with Storekeeper, Admin, or Owner permissions to load categories.
                    </p>
                  )}
                  {!categoriesQuery.isLoading && !categoriesQuery.isError && (categoriesQuery.data?.length ?? 0) === 0 && (
                    <p className="text-[11px] text-[#64748B]">
                      No material categories found. Create one on the left first.
                    </p>
                  )}
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="matCode">Material Code</Label>
                  <Input id="matCode" value={materialCode} onChange={(e) => setMaterialCode(e.target.value)} required />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="matName">Name</Label>
                  <Input id="matName" value={name} onChange={(e) => setName(e.target.value)} required />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="matUom">Unit</Label>
                  <select
                    id="matUom"
                    value={unitOfMeasure}
                    onChange={(e) =>
                      setUnitOfMeasure(e.target.value as "KG" | "PIECE" | "METRE" | "SQFT" | "LITRE" | "BOX")
                    }
                    className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                  >
                    <option value="KG">KG</option>
                    <option value="PIECE">PIECE</option>
                    <option value="METRE">METRE</option>
                    <option value="SQFT">SQFT</option>
                    <option value="LITRE">LITRE</option>
                    <option value="BOX">BOX</option>
                  </select>
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="matMin">Min Stock</Label>
                  <Input id="matMin" type="number" value={minimumStock} onChange={(e) => setMinimumStock(e.target.value)} />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="matInit">Opening Stock</Label>
                  <Input id="matInit" type="number" value={initialStock} onChange={(e) => setInitialStock(e.target.value)} />
                </div>
                <div className="sm:col-span-3 space-y-2">
                  {createMatMutation.isError && (
                    <p className="text-xs text-[#DC2626]">
                      {createMatMutation.error instanceof Error
                        ? createMatMutation.error.message
                        : "Failed to save material."}
                    </p>
                  )}
                  <Button type="submit" disabled={createMatMutation.isPending}>
                    Save Material
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>
        </div>
      )}

      <Card className="border-[#E2E8F0]">
        <CardHeader className="flex flex-wrap flex-row items-center justify-between gap-4">
          <CardTitle className="flex items-center gap-2 text-base">
            <Warehouse className="h-4 w-4 text-[#2563EB]" />
            Stock Balances ({materialsQuery.data?.totalElements ?? 0})
          </CardTitle>
          <div className="flex items-center gap-2">
            <Button
              size="sm"
              variant={lowStockOnly ? "default" : "outline"}
              onClick={() => setLowStockOnly((v) => !v)}
            >
              <AlertTriangle className="mr-1.5 h-3.5 w-3.5" />
              Low Stock
            </Button>
            <div className="relative w-60">
              <Search className="absolute left-2.5 top-2.5 h-4 w-4 text-[#94A3B8]" />
              <Input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search material..."
                className="pl-8"
              />
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {materialsQuery.isError ? (
            <p className="text-sm text-[#DC2626]">Sign in with Storekeeper, Admin, or Owner permissions to view inventory.</p>
          ) : (
            <div className="divide-y divide-[#E2E8F0]">
              {(materialsQuery.data?.items ?? []).map((m) => (
                <MaterialInventoryAdminRow
                  key={m.id}
                  material={m}
                  onAdjust={(id, type, qty) => adjustMutation.mutate({ id, type, qty })}
                  onSaved={() => void queryClient.invalidateQueries({ queryKey: ["materials"] })}
                />
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="text-base">Recent Stock Ledger Transactions</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="divide-y divide-[#E2E8F0] text-xs">
            {(transactionsQuery.data?.items ?? []).map((tx) => (
              <div key={tx.id} className="flex items-center justify-between py-2.5">
                <div>
                  <span className="font-medium text-[#0F172A]">{tx.materialName ?? tx.materialCode}</span>
                  <span className="ml-2 text-[#64748B]">{tx.remarks ?? tx.referenceType}</span>
                </div>
                <div className="flex items-center gap-2">
                  <Badge variant="neutral">{tx.transactionType}</Badge>
                  <span className="font-mono">{tx.quantity}</span>
                </div>
              </div>
            ))}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
