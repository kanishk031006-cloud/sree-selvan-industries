import { Link } from "react-router-dom";
import {
  ArrowRight,
  Award,
  Building2,
  CheckCircle2,
  Factory,
  Mail,
  MapPin,
  Phone,
  Quote,
  ShieldCheck,
  Target,
  Users,
  Wrench,
} from "lucide-react";
import { useSystemPublicInfo } from "@shared/hooks/useSystemInfo";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { COMPANY_PROFILE } from "@/data/companyProfile";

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

  const companyName = info?.companyName ?? COMPANY_PROFILE.name;
  const tagline = info?.tagline ?? COMPANY_PROFILE.brochureTagline;
  const address = info?.address ?? COMPANY_PROFILE.contact.fullAddress;

  return (
    <div className="space-y-12 pb-14">
      {/* Hero Banner */}
      <section
        className="relative overflow-hidden bg-cover bg-center py-10 text-white sm:py-16"
        style={{ backgroundImage: "url('/images/steel-rebars-bg.jpg')" }}
      >
        <div className="absolute inset-0 bg-gradient-to-r from-[#0B1120]/95 via-[#0F172A]/85 to-[#1E293B]/80" />
        <div className="relative z-10 mx-auto max-w-6xl space-y-5 px-4 sm:px-6 lg:px-8">
          <div className="flex flex-wrap items-center gap-2.5">
            <Badge className="border border-amber-400/40 bg-amber-500/20 text-amber-200">
              <Building2 className="mr-1.5 h-3.5 w-3.5" />
              About {companyName}
            </Badge>
            <Badge variant="dark" className="border-white/25 text-slate-200">
              {COMPANY_PROFILE.experienceYears} Years of Experience
            </Badge>
            <Badge variant="success">{COMPANY_PROFILE.brochureTagline}</Badge>
          </div>
          <h1 className="max-w-3xl text-2xl font-bold tracking-tight sm:text-4xl">
            Trusted Metal Fabrication Engineered in Erode, Tamil Nadu
          </h1>
          <p className="max-w-3xl text-sm leading-relaxed text-slate-200 sm:text-base">
            {COMPANY_PROFILE.aboutSummary}
          </p>
          <p className="max-w-2xl text-xs text-slate-300 sm:text-sm">
            {companyName} — {tagline}. {COMPANY_PROFILE.subTagline}.{" "}
            {COMPANY_PROFILE.designSlogan}.
          </p>
          <div className="flex flex-col gap-2.5 pt-2 sm:flex-row sm:flex-wrap sm:items-center sm:gap-3">
            <Link to="/ai-quotation" className="w-full sm:w-auto">
              <Button className="w-full sm:w-auto">
                Start AI Quotation
                <ArrowRight className="ml-1.5 h-4 w-4" />
              </Button>
            </Link>
            <Link to="/services" className="w-full sm:w-auto">
              <Button
                variant="outline"
                className="w-full border-white/30 bg-white/10 text-white hover:bg-white/20 sm:w-auto"
              >
                Explore Our Services
              </Button>
            </Link>
            <Link to="/gallery" className="w-full sm:w-auto">
              <Button
                variant="outline"
                className="w-full border-white/30 bg-transparent text-white hover:bg-white/15 sm:w-auto"
              >
                View Projects Gallery
              </Button>
            </Link>
          </div>
        </div>
      </section>

      {/* Our Mission & Industry Quote */}
      <section className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 gap-5 md:grid-cols-12">
          <Card className="border-[#E2E8F0] bg-white md:col-span-7">
            <CardHeader className="pb-2">
              <div className="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[#F97316]">
                <Target className="h-4 w-4" />
                Our Mission
              </div>
              <CardTitle className="mt-1 text-xl text-[#0F172A]">
                {COMPANY_PROFILE.designSlogan}
              </CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-sm leading-relaxed text-[#475569] sm:text-base">
                {COMPANY_PROFILE.mission}
              </p>
            </CardContent>
          </Card>

          <Card className="border-[#E2E8F0] bg-white md:col-span-5">
            <CardContent className="flex h-full flex-col justify-center gap-3 p-6">
              <Quote className="h-7 w-7 text-[#F97316]" aria-hidden="true" />
              <p className="font-display text-xl font-bold leading-snug text-[#0F172A]">
                &ldquo;{COMPANY_PROFILE.industryQuote}&rdquo;
              </p>
              <p className="text-xs font-medium text-[#64748B]">
                — {COMPANY_PROFILE.name}, Erode
              </p>
            </CardContent>
          </Card>
        </div>
      </section>

      {/* Proprietor Message */}
      <section className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <Card className="overflow-hidden border-[#E2E8F0] bg-white">
          <div className="grid grid-cols-1 lg:grid-cols-12">
            <div className="flex flex-col items-center justify-center gap-4 border-b border-[#E2E8F0] bg-[#F8FAFC] p-6 text-center lg:col-span-4 lg:border-b-0 lg:border-r lg:p-8">
              <div className="h-36 w-36 overflow-hidden rounded-2xl border-2 border-slate-200 bg-white shadow-sm">
                <img
                  src={COMPANY_PROFILE.proprietor.portrait}
                  alt={COMPANY_PROFILE.proprietor.name}
                  className="h-full w-full object-cover object-top"
                />
              </div>
              <div className="space-y-1">
                <Badge variant="default">
                  Proprietor
                </Badge>
                <h2 className="font-display text-xl font-extrabold tracking-tight text-[#0F172A]">
                  {COMPANY_PROFILE.proprietor.name}
                </h2>
              </div>
              <ul className="w-full space-y-2 border-t border-[#E2E8F0] pt-4 text-left text-xs text-[#475569]">
                {COMPANY_PROFILE.proprietor.roles.map((role) => (
                  <li key={role.organization} className="flex items-start gap-2">
                    <Award className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[#F97316]" />
                    <span>
                      <strong className="text-[#0F172A]">{role.title}:</strong>{" "}
                      {role.organization}
                    </span>
                  </li>
                ))}
              </ul>
            </div>

            <div className="space-y-4 p-6 sm:p-8 lg:col-span-8">
              <div className="space-y-1">
                <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
                  Leadership &amp; Legacy
                </p>
                <h2 className="font-display text-2xl font-extrabold text-[#0F172A]">
                  Proprietor Message
                </h2>
              </div>
              <div className="space-y-3.5 text-sm leading-relaxed text-[#334155]">
                {COMPANY_PROFILE.proprietor.messageParagraphs.map((para, idx) => (
                  <p key={idx}>{para}</p>
                ))}
              </div>
              <div className="flex flex-wrap items-center gap-3 border-t border-slate-100 pt-4 text-xs text-[#64748B]">
                <span className="font-semibold text-[#0F172A]">
                  {COMPANY_PROFILE.proprietor.name}
                </span>
                <span>•</span>
                <span>{COMPANY_PROFILE.name}, Erode</span>
              </div>
            </div>
          </div>
        </Card>
      </section>

      {/* Why Choose Us */}
      <section className="mx-auto max-w-6xl space-y-6 px-4 sm:px-6 lg:px-8">
        <div className="space-y-1">
          <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
            Trusted by Homeowners, Architects &amp; Civil Engineers
          </p>
          <h2 className="text-2xl font-bold text-[#0F172A]">Why Choose Us?</h2>
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {COMPANY_PROFILE.whyChooseUs.map((item) => (
            <Card key={item.title} className="border-[#E2E8F0] bg-[#F8FAFC]">
              <CardContent className="flex items-start gap-3 p-5">
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-[#F97316]" />
                <div className="space-y-1">
                  <h3 className="font-display text-sm font-bold text-[#0F172A]">
                    {item.title}
                  </h3>
                  <p className="text-xs leading-relaxed text-[#475569]">
                    {item.detail}
                  </p>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>

      {/* Core Pillars */}
      <section className="mx-auto max-w-6xl space-y-6 px-4 sm:px-6 lg:px-8">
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
      <section className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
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

      {/* Workshop Address & Direct Contact */}
      <section className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <Card className="border-[#E2E8F0]">
          <CardContent className="flex flex-wrap items-center justify-between gap-6 py-6">
            <div className="space-y-2">
              <div className="flex items-center gap-2 text-sm font-semibold text-[#0F172A]">
                <MapPin className="h-4 w-4 text-[#2563EB]" />
                <span>Registered Workshop &amp; Office</span>
              </div>
              <p className="text-sm text-[#475569]">{address}</p>
              <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-[#334155]">
                <a
                  href={`tel:${COMPANY_PROFILE.contact.phones[0].tel}`}
                  className="inline-flex items-center gap-1 font-medium hover:text-[#F97316]"
                >
                  <Phone className="h-3.5 w-3.5 text-[#B91C1C]" />
                  {COMPANY_PROFILE.contact.phones[0].display} |{" "}
                  {COMPANY_PROFILE.contact.phones[1].display}
                </a>
                <a
                  href={`mailto:${COMPANY_PROFILE.contact.email}`}
                  className="inline-flex items-center gap-1 font-medium hover:text-[#F97316]"
                >
                  <Mail className="h-3.5 w-3.5 text-[#F97316]" />
                  {COMPANY_PROFILE.contact.email}
                </a>
              </div>
              <p className="text-xs text-[#64748B]">
                Serving {COMPANY_PROFILE.contact.serviceAreas}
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
