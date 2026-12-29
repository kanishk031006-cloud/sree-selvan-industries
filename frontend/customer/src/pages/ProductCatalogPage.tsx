import { useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ArrowLeft, Search, ShoppingCart } from "lucide-react";
import { productsApi } from "@shared/api/phase3Api";
import { CartCheckoutDrawer } from "@/components/catalog/CartCheckoutDrawer";
import {
  CatalogProductCard,
  CatalogRawMaterialCard,
  ProductDetailOrderBox,
} from "@/components/catalog/CatalogOrderCards";
import { CategoryPricingBasisGrid } from "@shared/components/common/CategoryPricingBasis";
import { useCart } from "@/contexts/CartContext";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { COMPANY_PROFILE } from "@/data/companyProfile";

export function ProductCatalogPage() {
  const { id } = useParams<{ id?: string }>();
  const { pathname } = useLocation();
  const projectBasePath = pathname.startsWith("/customer/")
    ? "/customer/project-details"
    : "/project-details";
  const { itemCount, totalAmount, setIsOpen } = useCart();
  const [selectedCategory, setSelectedCategory] = useState<string>("");
  const [catalogView, setCatalogView] = useState<"ALL" | "FINISHED" | "CUSTOM" | "RAW">("ALL");
  const [search, setSearch] = useState("");

  const categoriesQuery = useQuery({
    queryKey: ["public-product-categories"],
    queryFn: () => productsApi.listCategories(),
    enabled: !id,
  });

  const productsQuery = useQuery({
    queryKey: ["public-products", selectedCategory, catalogView, search],
    queryFn: () =>
      productsApi.list({
        categoryId: selectedCategory || undefined,
        catalogGroup: catalogView === "FINISHED" || catalogView === "CUSTOM" ? catalogView : undefined,
        search: search || undefined,
        page: 0,
        size: 100,
      }),
    enabled: !id && catalogView !== "RAW",
  });

  const rawMaterialsQuery = useQuery({
    queryKey: ["public-raw-materials", search],
    queryFn: () => productsApi.listRawMaterials({ search: search || undefined }),
    enabled: !id && (catalogView === "RAW" || catalogView === "ALL"),
  });

  const detailQuery = useQuery({
    queryKey: ["public-product-detail", id],
    queryFn: () => productsApi.get(id!),
    enabled: Boolean(id),
  });

  if (id) {
    return (
      <div className="mx-auto max-w-5xl space-y-6 px-4 py-10">
        <Link to="/products" className="inline-flex items-center gap-1.5 text-sm font-medium text-[#2563EB] hover:underline">
          <ArrowLeft className="h-4 w-4" />
          Back to Product Catalog
        </Link>

        {detailQuery.isLoading ? (
          <p className="text-sm text-[#64748B]">Loading product details...</p>
        ) : detailQuery.isError || !detailQuery.data ? (
          <p className="text-sm text-[#DC2626]">Product not found.</p>
        ) : (
          <Card className="border-[#E2E8F0]">
            <CardHeader>
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="neutral">{detailQuery.data.product.categoryName}</Badge>
                <Badge variant="default">{detailQuery.data.product.pricingMethod}</Badge>
                <Badge variant="neutral">SKU: {detailQuery.data.product.sku}</Badge>
              </div>
              <CardTitle className="mt-2 text-2xl">{detailQuery.data.product.name}</CardTitle>
            </CardHeader>
            <CardContent className="space-y-6">
              {detailQuery.data.product.shortDescription && (
                <p className="text-sm text-[#475569]">{detailQuery.data.product.shortDescription}</p>
              )}
              {detailQuery.data.description && (
                <p className="text-sm text-[#334155]">{detailQuery.data.description}</p>
              )}

              <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
                <div>
                  <h3 className="mb-2 text-sm font-semibold text-[#0F172A]">Technical Specifications</h3>
                  {detailQuery.data.specifications.length === 0 ? (
                    <p className="text-xs text-[#64748B]">Custom dimensions and specs confirmed during quotation.</p>
                  ) : (
                    <ul className="divide-y divide-[#E2E8F0] rounded border border-[#E2E8F0] text-sm">
                      {detailQuery.data.specifications.map((s) => (
                        <li key={s.id} className="flex justify-between gap-3 px-3 py-2">
                          <span className="text-[#64748B]">{s.specKey}</span>
                          <span className="text-right font-medium text-[#0F172A]">
                            {s.specValue} {s.unit ?? ""}
                          </span>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>

                <div>
                  <h3 className="mb-2 text-sm font-semibold text-[#0F172A]">Fabrication Templates</h3>
                  {detailQuery.data.templates.length === 0 ? (
                    <p className="text-xs text-[#64748B]">Standard fabrication workflow applies.</p>
                  ) : (
                    <ul className="space-y-2 text-sm">
                      {detailQuery.data.templates.map((t) => (
                        <li key={t.id} className="rounded border border-[#E2E8F0] p-3">
                          <p className="font-medium text-[#0F172A]">{t.templateName}</p>
                          <p className="text-xs text-[#64748B]">
                            {t.defaultMaterialType ?? "Custom Material"} • {t.defaultFinishType ?? "Standard Finish"}
                          </p>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              </div>

              <div className="space-y-4 pt-2 border-t border-[#E2E8F0]">
                <ProductDetailOrderBox product={detailQuery.data.product} />
                <div className="flex flex-col gap-2 sm:flex-row sm:flex-wrap sm:gap-3">
                  <Link to="/ai-quotation" className="w-full sm:w-auto">
                    <Button variant="outline" className="w-full sm:w-auto">
                      Request Custom Quotation
                    </Button>
                  </Link>
                  <Button variant="outline" className="w-full sm:w-auto" onClick={() => setIsOpen(true)}>
                    <ShoppingCart className="mr-1.5 h-4 w-4" />
                    View Cart ({itemCount})
                  </Button>
                </div>
              </div>
            </CardContent>
          </Card>
        )}
        <CartCheckoutDrawer />
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 pb-24 pt-6 sm:py-10 sm:pb-12">
      <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-xl font-bold text-[#0F172A] sm:text-2xl">
            MS &amp; SS Steel Product &amp; Material Catalog
          </h1>
          <p className="text-sm text-[#64748B]">
            26 Raw Materials, 35 Finished Fabrication Products, and 10 Custom Steel Products with dual KG &amp; Sq.ft./R.ft./Piece pricing.
          </p>
        </div>
        <div className="flex w-full flex-col gap-2.5 sm:w-auto sm:flex-row sm:items-center sm:gap-3">
          <div className="relative w-full sm:w-72">
            <Search className="absolute left-2.5 top-3 h-4 w-4 text-[#94A3B8] sm:top-2.5" />
            <Input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search MS/SS pipes, gates, SKU..."
              className="pl-8"
            />
          </div>
          <Button
            variant={itemCount > 0 ? "default" : "outline"}
            onClick={() => setIsOpen(true)}
            className="w-full justify-between gap-2 sm:w-auto sm:justify-center"
          >
            <span className="inline-flex items-center gap-2">
              <ShoppingCart className="h-4 w-4" />
              Cart ({itemCount})
            </span>
            {itemCount > 0 && <span>• ₹{totalAmount.toLocaleString("en-IN")}</span>}
          </Button>
        </div>
      </div>

      <div className="space-y-2 rounded-xl border border-slate-200 bg-slate-50/80 p-3">
        <p className="text-xs font-semibold uppercase tracking-wide text-[#475569]">
          Standard Billing Units by Category
        </p>
        <CategoryPricingBasisGrid
          compact
          getHref={(item) => `${projectBasePath}/${item.slug}`}
        />
      </div>

      <div className="flex flex-col items-start justify-between gap-3 rounded-xl border border-orange-200/80 bg-orange-50/60 px-4 py-3 text-xs sm:flex-row sm:items-center">
        <p className="text-[#334155]">
          <strong className="text-[#171717]">{COMPANY_PROFILE.subTagline}:</strong>{" "}
          Grill Works, Helical Staircases, Compound Gates, Truss Works &amp; bespoke
          structures crafted with {COMPANY_PROFILE.experienceYears} years of experience.
        </p>
        <a
          href={`tel:${COMPANY_PROFILE.contact.phones[0].tel}`}
          className="shrink-0 font-semibold text-[#F97316] hover:underline"
        >
          Call {COMPANY_PROFILE.contact.phones[0].display} |{" "}
          {COMPANY_PROFILE.contact.phones[1].display}
        </a>
      </div>

      <div className="grid grid-cols-2 gap-2 sm:flex sm:flex-wrap sm:items-center">
        {(
          [
            { key: "ALL", label: "All Catalog (71)" },
            { key: "RAW", label: "Raw Materials (26)" },
            { key: "FINISHED", label: "Finished Products (35)" },
            { key: "CUSTOM", label: "Custom Fabrication (10)" },
          ] as const
        ).map((tab) => (
          <Button
            key={tab.key}
            size="sm"
            variant={catalogView === tab.key ? "default" : "outline"}
            className="h-9 whitespace-normal px-2.5 text-center text-xs leading-tight sm:h-8 sm:whitespace-nowrap sm:px-3"
            onClick={() => setCatalogView(tab.key)}
          >
            {tab.label}
          </Button>
        ))}
      </div>

      {catalogView !== "RAW" && (
        <div className="-mx-4 flex flex-nowrap gap-2 overflow-x-auto px-4 pb-1 sm:mx-0 sm:flex-wrap sm:overflow-visible sm:px-0 sm:pb-0">
          <Button
            size="sm"
            variant={selectedCategory === "" ? "default" : "outline"}
            className="shrink-0"
            onClick={() => setSelectedCategory("")}
          >
            All Categories
          </Button>
          {(categoriesQuery.data ?? []).map((cat) => (
            <Button
              key={cat.id}
              size="sm"
              variant={selectedCategory === cat.id ? "default" : "outline"}
              className="shrink-0"
              onClick={() => setSelectedCategory(cat.id)}
            >
              {cat.name}
            </Button>
          ))}
        </div>
      )}

      {catalogView !== "RAW" && (
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-[#0F172A]">
              Fabrication Products ({productsQuery.data?.items?.length ?? 0})
            </h2>
          </div>

          {productsQuery.isLoading ? (
            <p className="text-sm text-[#64748B]">Loading catalog...</p>
          ) : (productsQuery.data?.items ?? []).length === 0 ? (
            <Card className="border-[#E2E8F0]">
              <CardContent className="py-10 text-center text-sm text-[#64748B]">
                No products match your filter.
              </CardContent>
            </Card>
          ) : (
            <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {productsQuery.data!.items.map((p) => (
                <CatalogProductCard key={p.id} product={p} />
              ))}
            </div>
          )}
        </section>
      )}

      {(catalogView === "RAW" || (catalogView === "ALL" && (rawMaterialsQuery.data?.length ?? 0) > 0)) && (
        <section className="space-y-4 pt-2">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-[#0F172A]">
              MS &amp; SS Raw Materials ({rawMaterialsQuery.data?.length ?? 0})
            </h2>
          </div>

          {rawMaterialsQuery.isLoading ? (
            <p className="text-sm text-[#64748B]">Loading raw materials...</p>
          ) : (
            <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {(rawMaterialsQuery.data ?? []).map((mat) => (
                <CatalogRawMaterialCard key={mat.id} material={mat} />
              ))}
            </div>
          )}
        </section>
      )}
      <CartCheckoutDrawer />
    </div>
  );
}
