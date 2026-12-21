import { Link } from "react-router-dom";
import {
  ArrowRight,
  Award,
  Building2,
  CheckCircle2,
  Factory,
  MapPin,
  ShieldCheck,
  Users,
  Wrench,
} from "lucide-react";
import { useSystemPublicInfo } from "@shared/hooks/useSystemInfo";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";

const PRODUCTION_STAGES = [
  "1. Spec & CAD/BOM Verification",
  "2. Raw Material Allocation & Cutting",
  "3. Frame Bending & Fit-Up",
  "4. MIG / TIG / Arc Welding",
  "5. Grinding & Weld Finishing",
  "6. Quality Control Inspection",
  "7. Primer / Powder Coating",
  "8. Dispatch & Site Installation",
];

const CORE_VALUES = [
  {
    title: "Transparent Verified Pricing",
    description:
      "Every quotation is computed from verified material rates, area/BOM formulas, finishing specs, weight-distance transport, and GST—never guesswork.",
    icon: ShieldCheck,
  },
  {
    title: "IS-Grade Materials & Craftsmanship",
    description:
      "We fabricate using certified Mild Steel (MS), Stainless Steel (SS 304/316), and structural sections sourced from trusted regional suppliers.",
    icon: Award,
  },
  {
    title: "8-Stage Tracked Production",
    description:
      "From raw-material reservation in our Erode workshop to on-site installation, every order progresses through documented quality checkpoints.",
    icon: Factory,
  },
  {
    title: "B2C Homeowners & B2B Contractors",
    description:
      "Whether it is a single custom residential gate or multi-site industrial trusses for civil engineers, we support dedicated project workspaces.",
    icon: Users,
  },
];

export function AboutPage() {
  const publicInfoQuery = useSystemPublicInfo();
  const info = publicInfoQuery.data;

  const companyName = info?.companyName ?? "Sree Selvan Industries";
  const tagline = info?.tagline ?? "Smart Steel Fabrication & Business Management";
  const address =
    info?.address ??
    "324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.";

  return (
    <div className="space-y-12 pb-14">
      {/* Hero Banner */}
      <section
        className="relative overflow-hidden bg-cover bg-center py-10 text-white sm:py-16"
        style={{ backgroundImage: "url('/images/steel-rebars-bg.jpg')" }}
      >
        <div className="absolute inset-0 bg-gradient-to-r from-[#0B1120]/95 via-[#0F172A]/85 to-[#1E293B]/80" />
        <div className="relative z-10 mx-auto max-w-6xl space-y-5 px-4">
          <Badge className="border border-amber-400/40 bg-amber-500/20 text-amber-200">
            <Building2 className="mr-1.5 h-3.5 w-3.5" />
            About {companyName}
          </Badge>
          <h1 className="max-w-3xl text-2xl font-bold tracking-tight sm:text-4xl">
            Precision Steel Fabrication Engineered in Erode, Tamil Nadu
          </h1>
          <p className="max-w-2xl text-sm leading-relaxed text-slate-300 sm:text-base">
            {companyName} — {tagline}. We unite traditional metalworking expertise with AI-assisted specification
            intake, real-time inventory control, and GST-compliant operations to deliver durable residential,
            commercial, and industrial steelwork.
          </p>
          <div className="flex flex-col gap-2.5 pt-2 sm:flex-row sm:flex-wrap sm:items-center sm:gap-3">
            <Link to="/ai-quotation" className="w-full sm:w-auto">
              <Button className="w-full sm:w-auto">
                Start AI Quotation
                <ArrowRight className="ml-1.5 h-4 w-4" />
              </Button>
            </Link>
            <Link to="/products" className="w-full sm:w-auto">
              <Button variant="outline" className="w-full border-white/30 bg-white/10 text-white hover:bg-white/20 sm:w-auto">
                Explore Products
              </Button>
            </Link>
          </div>
        </div>
      </section>

      {/* Core Pillars */}
      <section className="mx-auto max-w-6xl space-y-6 px-4">
        <div className="space-y-1">
          <h2 className="text-2xl font-bold text-[#0F172A]">How We Work</h2>
          <p className="text-sm text-[#64748B]">
            Built for accuracy, durability, and end-to-end visibility from enquiry to installation.
          </p>
        </div>

        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          {CORE_VALUES.map((item) => {
            const Icon = item.icon;
            return (
              <Card key={item.title} className="border-[#E2E8F0]">
                <CardHeader className="flex flex-row items-center gap-3 space-y-0">
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-[#EFF6FF] text-[#2563EB]">
                    <Icon className="h-5 w-5" />
                  </div>
                  <CardTitle className="text-base">{item.title}</CardTitle>
                </CardHeader>
                <CardContent>
                  <p className="text-sm leading-relaxed text-[#475569]">{item.description}</p>
                </CardContent>
              </Card>
            );
          })}
        </div>
      </section>

      {/* 8-Stage Workshop Process */}
      <section className="mx-auto max-w-6xl px-4">
        <Card className="border-[#E2E8F0] bg-[#F8FAFC]">
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-lg">
              <Wrench className="h-5 w-5 text-[#2563EB]" />
              Our 8-Stage Workshop Production Workflow
            </CardTitle>
          </CardHeader>
          <CardContent className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {PRODUCTION_STAGES.map((stage) => (
              <div
                key={stage}
                className="flex items-center gap-2 rounded-lg border border-[#E2E8F0] bg-white px-3.5 py-3 text-xs font-medium text-[#1E293B]"
              >
                <CheckCircle2 className="h-4 w-4 shrink-0 text-[#16A34A]" />
                <span>{stage}</span>
              </div>
            ))}
          </CardContent>
        </Card>
      </section>

      {/* Workshop Address & Service Region */}
      <section className="mx-auto max-w-6xl px-4">
        <Card className="border-[#E2E8F0]">
          <CardContent className="flex flex-wrap items-center justify-between gap-6 py-6">
            <div className="space-y-1.5">
              <div className="flex items-center gap-2 text-sm font-semibold text-[#0F172A]">
                <MapPin className="h-4 w-4 text-[#2563EB]" />
                <span>Registered Workshop &amp; Office</span>
              </div>
              <p className="text-sm text-[#475569]">{address}</p>
              <p className="text-xs text-[#64748B]">
                Serving Erode, Perundurai, Tiruppur, Coimbatore, Salem, and surrounding Tamil Nadu industrial corridors.
              </p>
            </div>
            <div className="flex w-full flex-col gap-2.5 sm:w-auto sm:flex-row sm:gap-3">
              <Link to="/services" className="w-full sm:w-auto">
                <Button variant="outline" className="w-full sm:w-auto">
                  View Services
                </Button>
              </Link>
              <Link to="/contact" className="w-full sm:w-auto">
                <Button className="w-full sm:w-auto">Contact Us</Button>
              </Link>
            </div>
          </CardContent>
        </Card>
      </section>
    </div>
  );
}
