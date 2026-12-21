import { motion } from "framer-motion";
import { Link } from "react-router-dom";
import {
  ArrowRight,
  Bot,
  CheckCircle2,
  Database,
  Factory,
  FileText,
  Layers,
  MapPin,
  ShieldCheck,
  Truck,
  Users,
  Wrench,
} from "lucide-react";
import customFabricationBg from "@/assets/categories/custom-fabrication.jpg";
import railingsBalustradesBg from "@/assets/categories/railings-balustrades.jpg";
import safetyGrillsBg from "@/assets/categories/safety-grills.jpg";
import steelFramesTrussesBg from "@/assets/categories/steel-frames-trusses.jpg";
import steelGatesBg from "@/assets/categories/steel-gates.jpg";
import steelWindowsBg from "@/assets/categories/steel-windows.jpg";
import { CategoryPricingBasisGrid } from "@/components/common/CategoryPricingBasis";
import { SampleDataBanner } from "@/components/common/SampleDataBanner";
import { StatusBadge } from "@/components/common/StatusBadge";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { useSystemHealth, useSystemPublicInfo } from "@/hooks/useSystemInfo";

const SAMPLE_CATEGORIES = [
  {
    title: "Compound & Steel Gates",
    summary:
      "Custom mild steel and stainless steel entrance & compound gates tailored to site dimensions.",
    pricingMode: "Sq.ft. + Kg",
    image: steelGatesBg,
  },
  {
    title: "Steel Windows",
    summary:
      "Fabricated residential and commercial steel window frames built to specification.",
    pricingMode: "Sq.ft. / Kg Pricing",
    image: steelWindowsBg,
  },
  {
    title: "Safety Grills",
    summary:
      "Window, balcony, and staircase protection grills with configurable bar spacing.",
    pricingMode: "Kg (Weight-Based)",
    image: safetyGrillsBg,
  },
  {
    title: "Steel Staircases & Railings",
    summary:
      "MS structural staircases billed by step rate plus MS/SS balcony & staircase railings.",
    pricingMode: "Step Rate / Running Ft",
    image: railingsBalustradesBg,
  },
  {
    title: "Truss Work & Steel Sheds",
    summary:
      "Structural roof trusses, shed frames, and site-engineered steel assemblies.",
    pricingMode: "Sq.ft. Rate + Kg",
    image: steelFramesTrussesBg,
  },
  {
    title: "Custom Fabrication",
    summary:
      "Bespoke architectural and industrial steel fabrication driven by AI requirement intake.",
    pricingMode: "Validated BOM Quote",
    image: customFabricationBg,
  },
];

const WORKFLOW_STEPS = [
  {
    icon: Bot,
    title: "1. AI Requirement Intake",
    desc: "Natural-language chat collects dimensions, material preference, finish, and delivery address.",
  },
  {
    icon: FileText,
    title: "2. Deterministic Pricing",
    desc: "Backend engine computes approved area or BOM material costs, labour, transport, and GST.",
  },
  {
    icon: ShieldCheck,
    title: "3. Manager Approval",
    desc: "Every quotation undergoes manager verification before locking rate snapshots and issuing PDF.",
  },
  {
    icon: Factory,
    title: "4. Production & Delivery",
    desc: "Material reservation, 8-stage workshop updates, verified Razorpay/UPI billing, and POD delivery.",
  },
];

export function HomePage() {
  const healthQuery = useSystemHealth();
  const publicInfoQuery = useSystemPublicInfo();

  const companyName =
    publicInfoQuery.data?.companyName ?? "Sree Selvan Industries";
  const tagline =
    publicInfoQuery.data?.tagline ??
    "Smart Steel Fabrication & Business Management";
  const address =
    publicInfoQuery.data?.address ??
    "324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.";
  const isPreviewMode =
    healthQuery.data?.activeProfiles?.includes("preview") ?? false;

  return (
    <div className="space-y-16 pb-16">
      {/* Hero Section */}
      <section className="relative -mt-[84px] overflow-hidden bg-[#171717] pt-[84px] text-white">
        <div
          className="pointer-events-none absolute inset-0 opacity-15"
          aria-hidden="true"
          style={{
            backgroundImage:
              "radial-gradient(circle at 1px 1px, #94a3b8 1px, transparent 0)",
            backgroundSize: "24px 24px",
          }}
        />
        <div className="relative mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-24 lg:px-8">
          <motion.div
            initial={{ opacity: 0, y: 14 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45 }}
            className="grid grid-cols-1 items-center gap-12 lg:grid-cols-12"
          >
            <div className="space-y-6 lg:col-span-7">
              <div className="flex flex-wrap items-center gap-3">
                <Badge variant="dark" className="border-orange-500/40 text-orange-300">
                  {tagline}
                </Badge>
                {healthQuery.data ? (
                  <StatusBadge status={healthQuery.data.databaseStatus} />
                ) : healthQuery.isLoading ? (
                  <Badge variant="neutral">Connecting to Backend...</Badge>
                ) : (
                  <Badge variant="warning">Backend Offline (Start API)</Badge>
                )}
              </div>

              <h1 className="font-display text-3xl font-extrabold tracking-tight text-white sm:text-5xl">
                {companyName}
              </h1>
              <p className="max-w-2xl text-base leading-relaxed text-slate-300 sm:text-lg">
                Unified steel fabrication operations from customer enquiry and
                AI requirement collection to manager-approved quotations,
                inventory control, 8-stage workshop tracking, GST invoicing, and
                delivery confirmation.
              </p>

              <p className="flex items-start gap-2 text-sm text-slate-300">
                <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-[#F97316]" />
                <span>{address}</span>
              </p>

              <div className="flex flex-col gap-3 pt-2 sm:flex-row sm:flex-wrap">
                <Button size="lg" className="w-full sm:w-auto" asChild>
                  <Link to="/dashboard">
                    Open Business Dashboard
                    <ArrowRight className="h-4 w-4" />
                  </Link>
                </Button>
                <Button
                  size="lg"
                  variant="outline"
                  className="w-full border-slate-600 bg-transparent text-white hover:bg-slate-800 hover:text-white sm:w-auto"
                  asChild
                >
                  <Link to="/ai-quotation">Try AI Quotation Preview</Link>
                </Button>
              </div>
            </div>

            <div className="lg:col-span-5">
              <Card className="border-slate-700 bg-[#1E293B] text-white shadow-elevated">
                <CardHeader className="border-b border-slate-700/80 pb-4">
                  <div className="flex items-center justify-between">
                    <CardTitle className="text-white">
                      Phase 1 Live System Check
                    </CardTitle>
                    <Database className="h-5 w-5 text-[#F97316]" />
                  </div>
                  <CardDescription className="text-slate-300">
                    {isPreviewMode
                      ? "Real-time telemetry from Spring Boot (Preview H2 DB)"
                      : "Real-time telemetry from Spring Boot & PostgreSQL"}
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-4 pt-5 text-sm">
                  <div className="flex items-center justify-between border-b border-slate-700/60 pb-2.5">
                    <span className="text-slate-300">Platform Status</span>
                    <span className="font-semibold text-white">
                      {healthQuery.data?.status ?? "Awaiting Backend"}
                    </span>
                  </div>
                  <div className="flex items-center justify-between border-b border-slate-700/60 pb-2.5">
                    <span className="text-slate-300">
                      {isPreviewMode ? "Database (Preview Mode)" : "PostgreSQL Database"}
                    </span>
                    <span className="font-mono font-semibold text-orange-300">
                      {healthQuery.data?.databaseStatus ?? "OFFLINE"}
                    </span>
                  </div>
                  <div className="flex items-center justify-between border-b border-slate-700/60 pb-2.5">
                    <span className="text-slate-300">Configured RBAC Roles</span>
                    <span className="font-mono font-bold tabular-nums">
                      {healthQuery.data?.configuredRolesCount ?? "—"}
                    </span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-slate-300">System Settings Loaded</span>
                    <span className="font-mono font-bold tabular-nums">
                      {healthQuery.data?.configuredSettingsCount ?? "—"}
                    </span>
                  </div>
                </CardContent>
              </Card>
            </div>
          </motion.div>
        </div>
      </section>

      {/* Sample Notice + Product Categories */}
      <section className="mx-auto max-w-7xl space-y-8 px-4 sm:px-6 lg:px-8">
        <SampleDataBanner />

        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
          <div>
            <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
              Fabrication Catalog Overview
            </p>
            <h2 className="mt-1 font-display text-2xl font-extrabold text-[#171717] sm:text-3xl">
              Configurable Product Categories (Sample Preview)
            </h2>
          </div>
          <Button variant="outline" asChild>
            <Link to="/products">
              View All Categories
              <ArrowRight className="h-4 w-4" />
            </Link>
          </Button>
        </div>

        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="font-display text-base font-bold text-[#171717]">
              Standard Category Pricing Modes
            </h3>
            <span className="text-xs text-[#475569]">
              Transparent billing basis across workshop &amp; custom orders
            </span>
          </div>
          <CategoryPricingBasisGrid />
        </div>

        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {SAMPLE_CATEGORIES.map((category) => (
            <Card
              key={category.title}
              className="group/catcard relative flex flex-col justify-between overflow-hidden transition-all duration-700 ease-out hover:-translate-y-1 hover:border-orange-400/80 hover:shadow-[0_16px_38px_-10px_rgba(249,115,22,0.38),0_10px_24px_-8px_rgba(15,23,42,0.35)]"
            >
              <span
                aria-hidden="true"
                className="pointer-events-none absolute inset-0 z-0 overflow-hidden rounded-xl opacity-0 transition-opacity ease-in-out group-hover/catcard:opacity-100"
                style={{ transitionDuration: "850ms" }}
              >
                <span
                  className="absolute inset-0 scale-110 bg-cover bg-center transition-transform ease-out group-hover/catcard:scale-100"
                  style={{
                    backgroundImage: `url(${category.image})`,
                    transitionDuration: "950ms",
                  }}
                />
                <span className="absolute inset-0 bg-gradient-to-t from-slate-950/90 via-slate-900/70 to-slate-900/50" />
                <span className="absolute inset-0 rounded-xl ring-1 ring-inset ring-orange-400/75" />
                <span className="absolute inset-y-0 left-0 w-1/2 -translate-x-[150%] -skew-x-12 bg-gradient-to-r from-transparent via-orange-300/20 to-transparent transition-transform duration-1000 ease-in-out group-hover/catcard:translate-x-[280%]" />
              </span>

              <CardHeader className="relative z-10">
                <div className="mb-2 flex items-center justify-between">
                  <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-orange-50 text-[#F97316] transition-colors duration-500 group-hover/catcard:bg-[#F97316] group-hover/catcard:text-white">
                    <Wrench className="h-4 w-4" />
                  </div>
                  <Badge
                    variant="neutral"
                    className="transition-colors duration-500 group-hover/catcard:border-white/25 group-hover/catcard:bg-white/15 group-hover/catcard:text-white"
                  >
                    Sample Category
                  </Badge>
                </div>
                <CardTitle className="transition-colors duration-500 group-hover/catcard:text-white group-hover/catcard:drop-shadow-[0_1px_2px_rgba(0,0,0,0.9)]">
                  {category.title}
                </CardTitle>
                <CardDescription className="transition-colors duration-500 group-hover/catcard:text-slate-200">
                  {category.summary}
                </CardDescription>
              </CardHeader>
              <CardContent className="relative z-10 flex items-center justify-between border-t border-slate-100 pt-4 text-xs transition-colors duration-500 group-hover/catcard:border-white/20">
                <span className="font-medium text-[#475569] transition-colors duration-500 group-hover/catcard:text-slate-200">
                  {category.pricingMode}
                </span>
                <Link
                  to="/enquiry"
                  className="inline-flex min-h-[36px] items-center font-semibold text-[#F97316] transition-colors duration-500 hover:underline group-hover/catcard:text-orange-300"
                >
                  Enquire &rarr;
                </Link>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>

      {/* End-to-End Business Workflow */}
      <section className="border-y border-slate-200 bg-white py-14">
        <div className="mx-auto max-w-7xl space-y-8 px-4 sm:px-6 lg:px-8">
          <div className="max-w-2xl">
            <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
              Unified Business Architecture
            </p>
            <h2 className="mt-1 font-display text-2xl font-extrabold text-[#171717] sm:text-3xl">
              From First Enquiry to Confirmed Delivery
            </h2>
          </div>

          <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-4">
            {WORKFLOW_STEPS.map((step) => {
              const Icon = step.icon;
              return (
                <div
                  key={step.title}
                  className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-5"
                >
                  <div className="mb-3 flex h-10 w-10 items-center justify-center rounded-lg bg-[#1E293B] text-[#F97316]">
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="font-display text-base font-bold text-[#171717]">
                    {step.title}
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-[#475569]">
                    {step.desc}
                  </p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* Portals Entry Section */}
      <section className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          <Card>
            <CardHeader>
              <Layers className="h-6 w-6 text-[#F97316]" />
              <CardTitle className="mt-2">
                Sree Selvan Industries Dashboard
              </CardTitle>
              <CardDescription>
                Owner, Admin, Manager, Accountant, Storekeeper &amp; Supervisor
                operations hub.
              </CardDescription>
            </CardHeader>
            <CardContent>
              <Button className="w-full" asChild>
                <Link to="/dashboard">Open Admin Dashboard</Link>
              </Button>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <Users className="h-6 w-6 text-[#F97316]" />
              <CardTitle className="mt-2">Customer Portal (B2C &amp; B2B)</CardTitle>
              <CardDescription>
                Manage projects, review approved quotations, track workshop
                media, and pay invoices.
              </CardDescription>
            </CardHeader>
            <CardContent>
              <Button variant="secondary" className="w-full" asChild>
                <Link to="/customer/dashboard">Open Customer Portal</Link>
              </Button>
            </CardContent>
          </Card>
        </div>

        <div className="mt-8 flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 bg-white px-4 py-4 text-sm sm:px-6">
          <div className="flex items-center gap-2.5 text-[#1E293B]">
            <CheckCircle2 className="h-5 w-5 text-[#16A34A]" />
            <span>
              <strong>Shared REST &amp; WebSocket API:</strong> Designed for
              both this React Web App and the future Flutter Android App.
            </span>
          </div>
          <div className="flex items-center gap-2 text-xs font-medium text-[#475569]">
            <Truck className="h-4 w-4 text-[#F97316]" />
            <span>Phase 1 Foundation Active</span>
          </div>
        </div>
      </section>
    </div>
  );
}
