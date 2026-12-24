import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Package, Plus } from "lucide-react";
import { productsApi } from "@shared/api/phase3Api";
import { ProductCatalogAdminRow } from "@/components/catalog/CatalogAdminRows";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";

export function ProductsAdminPage() {
  const queryClient = useQueryClient();
  const [catName, setCatName] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [sku, setSku] = useState("");
  const [name, setName] = useState("");
  const [shortDescription, setShortDescription] = useState("");
  const [pricingMethod, setPricingMethod] = useState<"AREA_BASED" | "MATERIAL_BASED" | "HYBRID">("AREA_BASED");
  const [priceUnit, setPriceUnit] = useState("Sq.ft.");

  const categoriesQuery = useQuery({
    queryKey: ["admin-product-categories"],
    queryFn: () => productsApi.listCategories(),
  });

  const productsQuery = useQuery({
    queryKey: ["admin-products"],
    queryFn: () => productsApi.list({ page: 0, size: 100 }),
  });

  const createCatMutation = useMutation({
    mutationFn: () => productsApi.createCategory({ name: catName }),
    onSuccess: (created) => {
      setCatName("");
      setCategoryId(created.id);
      void queryClient.invalidateQueries({ queryKey: ["admin-product-categories"] });
    },
  });

  const createProdMutation = useMutation({
    mutationFn: () =>
      productsApi.create({
        categoryId,
        sku,
        name,
        shortDescription: shortDescription || undefined,
        pricingMethod,
        priceUnit,
        customizable: true,
        gstRatePercent: 18,
      }),
    onSuccess: () => {
      setSku("");
      setName("");
      setShortDescription("");
      void queryClient.invalidateQueries({ queryKey: ["admin-products"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Product & Template Management"
        description="Configure fabrication product categories, SKUs, and pricing modes."
      />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-base">Add Product Category</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createCatMutation.mutate();
              }}
              className="flex gap-2"
            >
              <Input
                value={catName}
                onChange={(e) => setCatName(e.target.value)}
                placeholder="e.g. Steel Gates"
                required
              />
              <Button type="submit" size="sm" disabled={createCatMutation.isPending}>
                <Plus className="h-4 w-4" />
              </Button>
            </form>
            <ul className="space-y-1.5 text-sm">
              {(categoriesQuery.data ?? []).map((c) => (
                <li key={c.id} className="flex items-center justify-between rounded border border-[#E2E8F0] px-3 py-2">
                  <span>{c.name}</span>
                  <Badge variant="neutral">{c.slug}</Badge>
                </li>
              ))}
            </ul>
          </CardContent>
        </Card>

        <Card className="border-[#E2E8F0] lg:col-span-2">
          <CardHeader>
            <CardTitle className="text-base">Create Product</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createProdMutation.mutate();
              }}
              className="grid grid-cols-1 gap-4 sm:grid-cols-2"
            >
              <div className="space-y-1.5">
                <Label htmlFor="prodCat">Category</Label>
                <select
                  id="prodCat"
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
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="prodSku">SKU</Label>
                <Input id="prodSku" value={sku} onChange={(e) => setSku(e.target.value)} placeholder="GATE-001" required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="prodName">Product Name</Label>
                <Input id="prodName" value={name} onChange={(e) => setName(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="prodMethod">Pricing Method</Label>
                <select
                  id="prodMethod"
                  value={pricingMethod}
                  onChange={(e) =>
                    setPricingMethod(e.target.value as "AREA_BASED" | "MATERIAL_BASED" | "HYBRID")
                  }
                  className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                >
                  <option value="AREA_BASED">Area (Sq.ft.)</option>
                  <option value="MATERIAL_BASED">Weight (Kg)</option>
                  <option value="HYBRID">Combined (Sq.ft. + Kg)</option>
                </select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="prodUnit">Billing Unit</Label>
                <select
                  id="prodUnit"
                  value={priceUnit}
                  onChange={(e) => setPriceUnit(e.target.value)}
                  className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-base sm:text-sm"
                >
                  <option value="Kg">Kg (e.g. Grill)</option>
                  <option value="Step Rate">Step Rate (e.g. Staircase)</option>
                  <option value="Sq.ft. + Kg">Sq.ft. + Kg (e.g. Compound Gate)</option>
                  <option value="Sq.ft. Rate + Kg">Sq.ft. Rate + Kg (e.g. Truss Work)</option>
                  <option value="Sq.ft.">Sq.ft.</option>
                  <option value="Running Feet">Running Feet</option>
                  <option value="Piece">Piece</option>
                </select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="prodDesc">Short Description</Label>
                <Input
                  id="prodDesc"
                  value={shortDescription}
                  onChange={(e) => setShortDescription(e.target.value)}
                />
              </div>
              <div className="sm:col-span-2">
                <Button type="submit" disabled={createProdMutation.isPending}>
                  {createProdMutation.isPending ? "Creating..." : "Create Product"}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      </div>

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Package className="h-4 w-4 text-[#2563EB]" />
            Catalog Products ({productsQuery.data?.totalElements ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="divide-y divide-[#E2E8F0]">
            {(productsQuery.data?.items ?? []).map((p) => (
              <ProductCatalogAdminRow
                key={p.id}
                product={p}
                onSaved={() => void queryClient.invalidateQueries({ queryKey: ["admin-products"] })}
              />
            ))}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
