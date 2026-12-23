import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ArrowRight, Flame, Hammer, Layers, ShieldCheck, Truck, Wrench } from "lucide-react";
import { productsApi } from "@shared/api/phase3Api";
import { CategoryPricingBasisGrid } from "@shared/components/common/CategoryPricingBasis";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";

const CORE_SERVICES = [
  {
    title: "Custom Steel & SS Fabrication",
    description:
      "Bespoke mild steel (MS) and stainless steel (SS 304/316) gates, safety grills, staircases, balconies, and compound fencing built to exact site dimensions.",
    icon: Hammer,
    badge: "Residential & B2B",
  },
  {
    title: "Precision Cutting, Bending & Rolling",
    description:
      "Accurate shearing, profile cutting, pipe bending, and sheet rolling for structural frames, trusses, and industrial sheds.",
    icon: Layers,
    badge: "Workshop",
  },
  {
    title: "MIG, TIG & Arc Welding",
    description:
      "Certified structural and decorative welding with clean weld-seam grinding and load-tested joint integrity.",
    icon: Flame,
    badge: "IS-Standard",
  },
  {
    title: "Surface Prep, Primer & Powder Coating",
    description:
      "Rust-inhibiting zinc/red-oxide priming, epoxy coats, and weather-resistant PU/powder finishes for long-term corrosion protection.",
    icon: ShieldCheck,
    badge: "Finishing",
  },
  {
    title: "On-Site Erection & Gate Automation",
    description:
      "Dedicated Erode & Tamil Nadu installation crew for heavy sliding/swing gates, motorized operators, and structural truss erection.",
    icon: Wrench,
    badge: "Site Service",
  },
  {
    title: "Weight- & Distance-Based Dispatch",
    description:
      "Scheduled workshop-to-site delivery with protective packaging and proof-of-delivery confirmation.",
    icon: Truck,
    badge: "Logistics",
  },
];

export function ServicesPage() {
  const templatesQuery = useQuery({
    queryKey: ["public-fabrication-templates"],
    queryFn: () => productsApi.listTemplates(),
  });

  return (
    <div className="mx-auto max-w-6xl space-y-8 px-4 py-6 sm:space-y-10 sm:py-10">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="max-w-2xl space-y-2">
          <Badge variant="default">Sree Selvan Industries • Erode</Badge>
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A] sm:text-3xl">
            Fabrication &amp; Installation Services
          </h1>
          <p className="text-sm text-[#64748B]">
            End-to-end steel fabrication from requirement intake and BOM estimation to 8-stage workshop production,
            finishing, and on-site installation.
          </p>
        </div>
        <div className="flex w-full flex-col gap-2.5 sm:w-auto sm:flex-row sm:gap-3">
          <Link to="/products" className="w-full sm:w-auto">
            <Button variant="outline" className="w-full sm:w-auto">
              Browse Catalog
            </Button>
          </Link>
          <Link to="/ai-quotation" className="w-full sm:w-auto">
            <Button className="w-full sm:w-auto">
              Request Custom Quote
              <ArrowRight className="ml-1.5 h-4 w-4" />
            </Button>
          </Link>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
        {CORE_SERVICES.map((svc) => {
          const Icon = svc.icon;
          return (
            <Card key={svc.title} className="border-[#E2E8F0]">
              <CardHeader>
                <div className="flex items-center justify-between">
                  <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[#EFF6FF] text-[#2563EB]">
                    <Icon className="h-5 w-5" />
                  </div>
                  <Badge variant="neutral">{svc.badge}</Badge>
                </div>
                <CardTitle className="mt-3 text-base">{svc.title}</CardTitle>
              </CardHeader>
              <CardContent>
                <p className="text-xs leading-relaxed text-[#475569]">{svc.description}</p>
              </CardContent>
            </Card>
          );
        })}
      </div>

      <Card className="border-[#E2E8F0] bg-[#F8FAFC]">
        <CardHeader className="pb-3">
          <CardTitle className="text-base">Standard Pricing Basis by Work Category</CardTitle>
        </CardHeader>
        <CardContent>
          <CategoryPricingBasisGrid
            getHref={(item) => `/project-details/${item.slug}`}
          />
        </CardContent>
      </Card>

      {(templatesQuery.data ?? []).length > 0 && (
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-lg">Standard Fabrication Templates</CardTitle>
          </CardHeader>
          <CardContent className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {templatesQuery.data!.map((tpl) => (
              <div key={tpl.id} className="rounded-lg border border-[#E2E8F0] p-4">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-medium text-[#0F172A]">{tpl.templateName}</span>
                  <Badge variant="neutral">{tpl.templateCode}</Badge>
                </div>
                <p className="mt-1 text-xs text-[#64748B]">
                  {tpl.defaultMaterialType ?? "Custom Steel"} • {tpl.defaultFinishType ?? "Standard Finish"}
                </p>
              </div>
            ))}
          </CardContent>
        </Card>
      )}
    </div>
  );
}
