import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import {
  ArrowRight,
  CheckCircle2,
  Flame,
  Hammer,
  Layers,
  Mail,
  Phone,
  ShieldCheck,
  Truck,
  Wrench,
} from "lucide-react";
import { productsApi } from "@shared/api/phase3Api";
import { CategoryPricingBasisGrid } from "@shared/components/common/CategoryPricingBasis";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { COMPANY_PROFILE } from "@/data/companyProfile";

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
    <div className="mx-auto max-w-6xl space-y-10 px-4 py-6 sm:px-6 sm:py-10 lg:px-8">
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="max-w-2xl space-y-2">
          <div className="flex flex-wrap items-center gap-2">
            <Badge variant="default">
              {COMPANY_PROFILE.name} • Erode
            </Badge>
            <Badge variant="neutral">{COMPANY_PROFILE.subTagline}</Badge>
          </div>
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A] sm:text-3xl">
            Fabrication &amp; Installation Services
          </h1>
          <p className="text-sm text-[#64748B]">
            {COMPANY_PROFILE.designSlogan}. Serving customers for over 25 years from
            small residential projects to large commercial installations, with
            end-to-end 8-stage workshop production, finishing, and on-site installation.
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

      {/* Signature Brochure Services */}
      <section className="space-y-4">
        <div className="space-y-1">
          <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
            Our Services
          </p>
          <h2 className="font-display text-xl font-bold text-[#0F172A] sm:text-2xl">
            Signature Iron &amp; Steel Works
          </h2>
        </div>

        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
          {COMPANY_PROFILE.signatureServices.map((svc) => (
            <Card
              key={svc.id}
              className="group flex flex-col overflow-hidden border-[#E2E8F0] transition-all duration-300 hover:-translate-y-0.5 hover:shadow-elevated"
            >
              <div className="relative h-44 w-full overflow-hidden bg-slate-100">
                <img
                  src={svc.image}
                  alt={svc.title}
                  loading="lazy"
                  className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                />
                <div
                  className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-transparent"
                  aria-hidden="true"
                />
                <Badge className="absolute left-3 top-3 border border-white/25 bg-[#171717]/80 text-white backdrop-blur-sm">
                  {svc.pricingBasis}
                </Badge>
              </div>
              <CardHeader className="pb-2">
                <CardTitle className="text-lg">{svc.title}</CardTitle>
                <p className="text-xs leading-relaxed text-[#475569]">
                  {svc.description}
                </p>
              </CardHeader>
              <CardContent className="flex flex-1 flex-col justify-between space-y-4">
                <ul className="space-y-1.5 text-xs text-[#334155]">
                  {svc.highlights.map((h) => (
                    <li key={h} className="flex items-start gap-2">
                      <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[#16A34A]" />
                      <span>{h}</span>
                    </li>
                  ))}
                </ul>
                <div className="flex items-center justify-between border-t border-slate-100 pt-3 text-xs">
                  <Link
                    to={
                      svc.projectSlug
                        ? `/project-details/${svc.projectSlug}`
                        : "/ai-quotation"
                    }
                    className="inline-flex items-center gap-1 font-semibold text-[#F97316] hover:underline"
                  >
                    Share requirements
                    <ArrowRight className="h-3.5 w-3.5" />
                  </Link>
                  <Link
                    to="/gallery"
                    className="font-medium text-[#2563EB] hover:underline"
                  >
                    View Gallery
                  </Link>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>

      {/* Workshop Capabilities */}
      <section className="space-y-4">
        <div className="space-y-1">
          <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
            Workshop Capabilities
          </p>
          <h2 className="font-display text-xl font-bold text-[#0F172A]">
            Skilled Team &amp; Modern Fabrication Tools
          </h2>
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
                  <p className="text-xs leading-relaxed text-[#475569]">
                    {svc.description}
                  </p>
                </CardContent>
              </Card>
            );
          })}
        </div>
      </section>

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

      {/* Why Choose Us & Direct Contact CTA */}
      <Card className="border-[#E2E8F0] bg-white">
        <CardContent className="grid grid-cols-1 gap-6 p-6 lg:grid-cols-12 lg:items-center">
          <div className="space-y-3 lg:col-span-7">
            <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
              Why Choose Us?
            </p>
            <h2 className="font-display text-xl font-bold text-[#0F172A]">
              {COMPANY_PROFILE.brochureTagline}
            </h2>
            <ul className="grid grid-cols-1 gap-2 text-xs text-[#334155] sm:grid-cols-2">
              {COMPANY_PROFILE.whyChooseUs.map((item) => (
                <li key={item.title} className="flex items-start gap-2">
                  <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[#F97316]" />
                  <span>{item.title}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="space-y-3 rounded-xl border border-[#E2E8F0] bg-[#F8FAFC] p-4 lg:col-span-5">
            <p className="text-xs font-semibold text-[#F97316]">
              Discuss your project with our team
            </p>
            <div className="space-y-1.5 text-sm font-semibold">
              <a
                href={`tel:${COMPANY_PROFILE.contact.phones[0].tel}`}
                className="flex items-center gap-2 text-[#0F172A] hover:text-[#F97316]"
              >
                <Phone className="h-4 w-4 text-[#F97316]" />
                {COMPANY_PROFILE.contact.phones[0].display} |{" "}
                {COMPANY_PROFILE.contact.phones[1].display}
              </a>
              <a
                href={`mailto:${COMPANY_PROFILE.contact.email}`}
                className="flex items-center gap-2 break-all text-xs font-medium text-[#475569] hover:text-[#F97316]"
              >
                <Mail className="h-4 w-4 shrink-0 text-[#F97316]" />
                {COMPANY_PROFILE.contact.email}
              </a>
            </div>
            <Button className="w-full" asChild>
              <Link to="/contact">Visit Contact Page</Link>
            </Button>
          </div>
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
