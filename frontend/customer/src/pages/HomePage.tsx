import { motion } from "framer-motion";
import { Link } from "react-router-dom";
import {
  ArrowRight,
  Award,
  Bot,
  CheckCircle2,
  Factory,
  FileText,
  Mail,
  MapPin,
  Phone,
  Quote,
  ShieldCheck,
  Star,
  Target,
  Truck,
  Users,
  Wrench,
} from "lucide-react";
import { COMPANY_PROFILE } from "@/data/companyProfile";
import customFabricationBg from "@/assets/categories/custom-fabrication.jpg";
import railingsBalustradesBg from "@/assets/categories/railings-balustrades.jpg";
import safetyGrillsBg from "@/assets/categories/safety-grills.jpg";
import steelFramesTrussesBg from "@/assets/categories/steel-frames-trusses.jpg";
import steelGatesBg from "@/assets/categories/steel-gates.jpg";
import steelWindowsBg from "@/assets/categories/steel-windows.jpg";
import { CategoryPricingBasisGrid } from "@shared/components/common/CategoryPricingBasis";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@shared/components/ui/card";
import { useSystemPublicInfo } from "@shared/hooks/useSystemInfo";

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
    title: "2. Transparent Pricing",
    desc: "Instant estimates using approved area, step, or weight rates, labour, transport, and GST.",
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

const CUSTOMER_REVIEWS = [
  {
    customer: "Karthikeyan S.",
    initials: "KS",
    location: "Erode",
    product: "MS Swing Compound Gate",
    projectType: "Residential Gate",
    rating: 5,
    image: "/images/catalog/ms-gate.jpg",
    review:
      "Heavy gauge finish, clean welding joints, and smooth alignment at our compound entrance. Delivered right on schedule with clear GST billing.",
  },
  {
    customer: "Priya Narayanan",
    initials: "PN",
    location: "Perundurai",
    product: "MS C-Channel Staircase",
    projectType: "Duplex Staircase",
    rating: 5,
    image: "/images/catalog/steel-staircase.jpg",
    review:
      "Step-rate pricing was transparent from day one. The staircase feels rock solid and the powder-coated handrails look great in our home.",
  },
  {
    customer: "Murugesan K.",
    initials: "MK",
    location: "Bhavani",
    product: "Industrial Roof Truss Shed",
    projectType: "Warehouse Shed",
    rating: 5,
    image: "/images/catalog/steel-shed.jpg",
    review:
      "Neat fabrication for our 30×20 ft storage shed with both sq.ft. and weight rates explained clearly before work started. Strong installation team.",
  },
  {
    customer: "Anitha Ramesh",
    initials: "AR",
    location: "Gobichettipalayam",
    product: "SS 304 Staircase Railing",
    projectType: "Balcony & Stairs",
    rating: 5,
    image: "/images/catalog/ss-railing.jpg",
    review:
      "Brushed SS 304 finish looks spotless even after monsoon rains. Measurements matched our balcony perfectly with zero rework needed.",
  },
  {
    customer: "Senthil Kumar",
    initials: "SK",
    location: "Chithode",
    product: "Window Safety Grill",
    projectType: "Home Safety",
    rating: 5,
    image: "/images/catalog/safety-grills.jpg",
    review:
      "Billed fairly by weight with neat primer coating and sturdy fitting across all six bedroom windows. Fast response and friendly workshop team.",
  },
  {
    customer: "Lakshmi Builders",
    initials: "LB",
    location: "Sathyamangalam",
    product: "Powder-Coated Grid Window",
    projectType: "Commercial Site",
    rating: 4,
    image: "/images/catalog/steel-windows.jpg",
    review:
      "Consistent frame sizing across our apartment site made mason installation effortless. Reliable partner for repeat MS and SS orders.",
  },
];

export function HomePage() {
  const publicInfoQuery = useSystemPublicInfo();

  const companyName =
    publicInfoQuery.data?.companyName ?? "Sree Selvan Industries";
  const tagline =
    publicInfoQuery.data?.tagline ??
    "Smart Steel Fabrication & Business Management";
  const address =
    publicInfoQuery.data?.address ??
    "324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.";

  return (
    <div className="space-y-16 pb-16">
      {/* Hero Section */}
      <section
        className="relative -mt-[84px] overflow-hidden bg-[#171717] bg-cover bg-center pt-[84px] text-white"
        style={{ backgroundImage: "url('/images/home-hero-bg.jpg')" }}
      >
        <div
          className="pointer-events-none absolute inset-0 bg-gradient-to-r from-[#0B0F17]/85 via-[#0F172A]/60 to-[#0B0F17]/55"
          aria-hidden="true"
        />
        <div
          className="pointer-events-none absolute inset-0 bg-gradient-to-t from-[#0B0F17]/75 via-transparent to-[#0B0F17]/40"
          aria-hidden="true"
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
                <Badge variant="success">Custom Fabrication &amp; GST Billing</Badge>
                <Badge variant="dark" className="border-white/25 text-slate-200">
                  {COMPANY_PROFILE.brochureTagline} • {COMPANY_PROFILE.experienceYears} Years
                </Badge>
              </div>

              <h1 className="font-display text-3xl font-extrabold tracking-tight text-white sm:text-5xl">
                {companyName}
              </h1>
              <p className="max-w-2xl text-base leading-relaxed text-slate-300 sm:text-lg">
                {COMPANY_PROFILE.aboutSummary}
              </p>

              <p className="flex items-start gap-2 text-sm text-slate-300">
                <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-[#F97316]" />
                <span>{address}</span>
              </p>

              <div className="flex flex-col gap-3 pt-2 sm:flex-row sm:flex-wrap">
                <Button size="lg" className="w-full sm:w-auto" asChild>
                  <Link to="/customer/dashboard">
                    Open Customer Portal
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
              <Card className="border-white/15 bg-[#1E293B]/75 text-white shadow-elevated backdrop-blur-md">
                <CardHeader className="border-b border-slate-700/80 pb-4">
                  <div className="flex items-center justify-between">
                    <CardTitle className="text-white">
                      Workshop Highlights
                    </CardTitle>
                    <ShieldCheck className="h-5 w-5 text-[#F97316]" />
                  </div>
                  <CardDescription className="text-slate-300">
                    Quality steel fabrication &amp; installation in Erode
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-4 pt-5 text-sm">
                  <div className="flex items-center justify-between border-b border-slate-700/60 pb-2.5">
                    <span className="text-slate-300">Experience</span>
                    <span className="font-bold text-orange-300">
                      Over 25 Years
                    </span>
                  </div>
                  <div className="flex items-center justify-between border-b border-slate-700/60 pb-2.5">
                    <span className="text-slate-300">Custom Steel Works</span>
                    <span className="font-semibold text-white">
                      Grills, Helical Stairs, Gates &amp; Trusses
                    </span>
                  </div>
                  <div className="flex items-center justify-between border-b border-slate-700/60 pb-2.5">
                    <span className="text-slate-300">Billing Options</span>
                    <span className="font-semibold text-orange-300">
                      Kg • Step • Sq.ft.
                    </span>
                  </div>
                  <div className="flex items-center justify-between border-b border-slate-700/60 pb-2.5">
                    <span className="text-slate-300">Order Tracking</span>
                    <span className="font-bold">8 Workshop Stages</span>
                  </div>
                  <div className="flex items-center justify-between border-b border-slate-700/60 pb-2.5">
                    <span className="text-slate-300">Tax &amp; Compliance</span>
                    <span className="font-bold">GST Invoicing</span>
                  </div>
                  <div className="flex flex-wrap items-center justify-between gap-2 pt-0.5 text-xs">
                    <a
                      href={`tel:${COMPANY_PROFILE.contact.phones[0].tel}`}
                      className="inline-flex items-center gap-1.5 font-semibold text-white hover:text-orange-300"
                    >
                      <Phone className="h-3.5 w-3.5 text-[#F97316]" />
                      {COMPANY_PROFILE.contact.phones[0].display} |{" "}
                      {COMPANY_PROFILE.contact.phones[1].display}
                    </a>
                    <a
                      href={`mailto:${COMPANY_PROFILE.contact.email}`}
                      className="inline-flex items-center gap-1 text-slate-300 hover:text-orange-300"
                    >
                      <Mail className="h-3.5 w-3.5 text-[#F97316]" />
                      Email
                    </a>
                  </div>
                </CardContent>
              </Card>
            </div>
          </motion.div>
        </div>
      </section>

      {/* Product Categories */}
      <section className="mx-auto max-w-7xl space-y-8 px-4 sm:px-6 lg:px-8">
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
          <CategoryPricingBasisGrid
            getHref={(item) => `/project-details/${item.slug}`}
          />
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
                  to="/ai-quotation"
                  className="inline-flex min-h-[36px] items-center font-semibold text-[#F97316] transition-colors duration-500 hover:underline group-hover/catcard:text-orange-300"
                >
                  Enquire &rarr;
                </Link>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>

      {/* Why Choose Us & Our Mission */}
      <section className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <Card className="border-slate-200 bg-white lg:col-span-7">
            <CardHeader>
              <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
                {COMPANY_PROFILE.designSlogan}
              </p>
              <CardTitle className="mt-1 text-2xl">Why Choose Us?</CardTitle>
              <CardDescription>
                Trusted across Erode by homeowners, architects, and civil engineers.
              </CardDescription>
            </CardHeader>
            <CardContent className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              {COMPANY_PROFILE.whyChooseUs.map((item) => (
                <div
                  key={item.title}
                  className="flex items-start gap-2.5 rounded-xl border border-slate-100 bg-[#F8FAFC] p-3.5"
                >
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[#F97316]" />
                  <div>
                    <p className="text-sm font-bold text-[#171717]">
                      {item.title}
                    </p>
                    <p className="mt-0.5 text-xs leading-relaxed text-[#475569]">
                      {item.detail}
                    </p>
                  </div>
                </div>
              ))}
            </CardContent>
          </Card>

          <div className="flex flex-col gap-5 lg:col-span-5">
            <Card className="flex-1 border-slate-200 bg-white">
              <CardHeader className="pb-2">
                <div className="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[#F97316]">
                  <Target className="h-4 w-4" />
                  Our Mission
                </div>
                <CardTitle className="text-lg text-[#171717]">
                  {COMPANY_PROFILE.brochureTagline}
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-3">
                <p className="text-sm leading-relaxed text-[#475569]">
                  {COMPANY_PROFILE.mission}
                </p>
                <p className="border-t border-slate-200 pt-3 text-xs italic text-[#64748B]">
                  &ldquo;{COMPANY_PROFILE.industryQuote}&rdquo;
                </p>
              </CardContent>
            </Card>

            <Card className="border-slate-200 bg-white">
              <CardContent className="flex items-center justify-between gap-4 p-5">
                <div className="flex items-center gap-3.5">
                  <div className="h-14 w-14 shrink-0 overflow-hidden rounded-xl border border-slate-200">
                    <img
                      src={COMPANY_PROFILE.proprietor.portrait}
                      alt={COMPANY_PROFILE.proprietor.name}
                      className="h-full w-full object-cover object-top"
                    />
                  </div>
                  <div>
                    <p className="inline-flex items-center gap-1 text-[11px] font-bold uppercase tracking-wider text-[#F97316]">
                      <Award className="h-3.5 w-3.5" />
                      Proprietor
                    </p>
                    <p className="font-display text-sm font-extrabold text-[#171717]">
                      {COMPANY_PROFILE.proprietor.name}
                    </p>
                    <p className="text-xs text-[#64748B]">
                      VP, Erode District Steel Fabrication Association
                    </p>
                  </div>
                </div>
                <Button variant="outline" size="sm" asChild>
                  <Link to="/about">About</Link>
                </Button>
              </CardContent>
            </Card>
          </div>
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

      {/* Customer Reviews */}
      <section className="mx-auto max-w-7xl space-y-8 px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
          <div>
            <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
              Trusted Across Erode
            </p>
            <h2 className="mt-1 font-display text-2xl font-extrabold text-[#171717] sm:text-3xl">
              Customer Reviews &amp; Completed Work
            </h2>
          </div>
          <div className="inline-flex items-center gap-2 rounded-full border border-amber-200 bg-amber-50 px-3.5 py-1.5 text-xs font-semibold text-amber-950">
            <div className="flex items-center gap-0.5 text-[#F59E0B]" aria-hidden="true">
              {Array.from({ length: 5 }).map((_, idx) => (
                <Star key={idx} className="h-3.5 w-3.5 fill-current" />
              ))}
            </div>
            <span>4.8 / 5 from homeowners &amp; builders</span>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
          {CUSTOMER_REVIEWS.map((item) => (
            <Card
              key={item.customer}
              className="group flex flex-col overflow-hidden border-slate-200 bg-white transition-all duration-300 hover:-translate-y-0.5 hover:shadow-elevated"
            >
              <div className="relative h-48 w-full overflow-hidden bg-slate-100">
                <img
                  src={item.image}
                  alt={item.product}
                  loading="lazy"
                  className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                />
                <div
                  className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/60 via-black/15 to-transparent"
                  aria-hidden="true"
                />
                <Badge className="absolute left-3 top-3 border border-white/25 bg-[#171717]/80 text-white backdrop-blur-sm">
                  {item.product}
                </Badge>
                <span className="absolute bottom-2.5 right-3 rounded-full bg-white/90 px-2.5 py-0.5 text-[10px] font-semibold text-[#171717] backdrop-blur-sm">
                  {item.projectType}
                </span>
              </div>

              <CardContent className="flex flex-1 flex-col justify-between p-5 pt-5 sm:p-5 sm:pt-5">
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <div
                      className="flex items-center gap-0.5 text-[#F59E0B]"
                      aria-label={`${item.rating} out of 5 stars`}
                    >
                      {Array.from({ length: 5 }).map((_, idx) => (
                        <Star
                          key={idx}
                          className={`h-4 w-4 ${idx < item.rating ? "fill-current" : "text-slate-300"}`}
                        />
                      ))}
                    </div>
                    <Quote className="h-4 w-4 text-orange-300" aria-hidden="true" />
                  </div>
                  <p className="text-sm leading-relaxed text-[#334155]">
                    &ldquo;{item.review}&rdquo;
                  </p>
                </div>

                <div className="mt-5 flex items-center gap-3 border-t border-slate-100 pt-3.5">
                  <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-[#1E293B] text-xs font-bold text-orange-300">
                    {item.initials}
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-bold text-[#171717]">
                      {item.customer}
                    </p>
                    <p className="flex items-center gap-1 text-xs text-[#64748B]">
                      <MapPin className="h-3 w-3 text-[#F97316]" />
                      {item.location}
                    </p>
                  </div>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>

      {/* Portals Entry Section */}
      <section className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          <Card>
            <CardHeader>
              <Bot className="h-6 w-6 text-[#F97316]" />
              <CardTitle className="mt-2">
                AI Quotation &amp; Estimator
              </CardTitle>
              <CardDescription>
                Describe your gate, grill, staircase, or truss work in plain
                language for instant itemized GST estimates.
              </CardDescription>
            </CardHeader>
            <CardContent>
              <Button className="w-full" asChild>
                <Link to="/ai-quotation">Request Instant Quote</Link>
              </Button>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <Users className="h-6 w-6 text-[#F97316]" />
              <CardTitle className="mt-2">Customer Portal</CardTitle>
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
              <strong>End-to-End Fabrication Tracking:</strong> From custom
              enquiry and quotation approval to workshop updates and delivery.
            </span>
          </div>
          <div className="flex items-center gap-2 text-xs font-medium text-[#475569]">
            <Truck className="h-4 w-4 text-[#F97316]" />
            <span>Serving Erode &amp; Surrounding Regions</span>
          </div>
        </div>
      </section>
    </div>
  );
}
