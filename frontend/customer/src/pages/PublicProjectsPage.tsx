import { useState } from "react";
import { Link } from "react-router-dom";
import { ArrowRight, CheckCircle2, FolderKanban, Images } from "lucide-react";
import { projectsApi } from "@shared/api/phase2Api";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { COMPANY_PROFILE } from "@/data/companyProfile";
import { useQuery } from "@tanstack/react-query";

export function PublicProjectsPage() {
  const [selectedType, setSelectedType] = useState<string>("ALL");

  const showcaseQuery = useQuery({
    queryKey: ["public-projects-showcase"],
    queryFn: () => projectsApi.showcase(24),
  });

  const items = showcaseQuery.data ?? [];
  const projectTypes = Array.from(
    new Set(items.map((p) => p.projectType).filter((t): t is string => Boolean(t)))
  );

  const filtered =
    selectedType === "ALL" ? items : items.filter((p) => p.projectType === selectedType);

  const brochureHighlights = COMPANY_PROFILE.galleryItems.filter(
    (item) => item.source === "Brochure Showcase"
  );

  return (
    <div className="mx-auto max-w-6xl space-y-10 px-4 py-6 sm:px-6 sm:py-10 lg:px-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="max-w-2xl space-y-2">
          <div className="flex flex-wrap gap-2">
            <Badge variant="default">Verified Works</Badge>
            <Badge variant="neutral">
              {COMPANY_PROFILE.experienceYears} Years of Delivery
            </Badge>
          </div>
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A] sm:text-3xl">
            Completed Fabrication Projects
          </h1>
          <p className="text-sm text-[#64748B]">
            Over 25 years of delivering grill works, helical staircases, compound gates,
            roofing truss works, and custom structural steel fabrication for homeowners,
            architects, and civil engineers across Erode and Tamil Nadu.
          </p>
        </div>
        <div className="flex w-full flex-col gap-2.5 sm:w-auto sm:flex-row sm:gap-3">
          <Link to="/gallery" className="w-full sm:w-auto">
            <Button variant="outline" className="w-full sm:w-auto">
              <Images className="mr-1.5 h-4 w-4" />
              Full Gallery
            </Button>
          </Link>
          <Link to="/register" className="w-full sm:w-auto">
            <Button variant="outline" className="w-full sm:w-auto">
              Contractor Portal
            </Button>
          </Link>
          <Link to="/ai-quotation" className="w-full sm:w-auto">
            <Button className="w-full sm:w-auto">
              Start a Project
              <ArrowRight className="ml-1.5 h-4 w-4" />
            </Button>
          </Link>
        </div>
      </div>

      {/* Signature Project Domains */}
      <section className="space-y-3">
        <h2 className="font-display text-lg font-bold text-[#0F172A]">
          Project Categories We Deliver
        </h2>
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
          {COMPANY_PROFILE.signatureServices.map((svc) => (
            <div
              key={svc.id}
              className="rounded-xl border border-slate-200 bg-white p-3.5 text-xs"
            >
              <p className="font-display font-bold text-[#171717]">{svc.title}</p>
              <p className="mt-1 leading-relaxed text-[#475569]">
                {svc.description}
              </p>
            </div>
          ))}
        </div>
      </section>

      {projectTypes.length > 0 && (
        <div className="flex flex-wrap gap-2">
          <Button
            size="sm"
            variant={selectedType === "ALL" ? "default" : "outline"}
            onClick={() => setSelectedType("ALL")}
          >
            All Projects
          </Button>
          {projectTypes.map((type) => (
            <Button
              key={type}
              size="sm"
              variant={selectedType === type ? "default" : "outline"}
              onClick={() => setSelectedType(type)}
            >
              {type}
            </Button>
          ))}
        </div>
      )}

      {/* Brochure Completed Works Highlight Grid */}
      <section className="space-y-4">
        <div className="flex flex-wrap items-end justify-between gap-2">
          <div>
            <p className="text-xs font-bold uppercase tracking-wider text-[#F97316]">
              From Our Brochure Showcase
            </p>
            <h2 className="font-display text-xl font-bold text-[#0F172A]">
              Featured Installations — Erode Region
            </h2>
          </div>
          <Link
            to="/gallery"
            className="text-xs font-semibold text-[#2563EB] hover:underline"
          >
            View all {COMPANY_PROFILE.galleryItems.length} gallery photos &rarr;
          </Link>
        </div>

        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {brochureHighlights.map((item) => (
            <Card key={item.id} className="overflow-hidden border-[#E2E8F0]">
              <div className="relative h-48 w-full overflow-hidden bg-slate-100">
                <img
                  src={item.image}
                  alt={item.title}
                  loading="lazy"
                  className="h-full w-full object-cover"
                />
                <Badge className="absolute left-3 top-3 border border-white/25 bg-[#171717]/80 text-white backdrop-blur-sm">
                  {item.category}
                </Badge>
              </div>
              <CardContent className="space-y-1 p-4">
                <h3 className="font-display text-sm font-bold text-[#0F172A]">
                  {item.title}
                </h3>
                <p className="text-xs leading-relaxed text-[#475569]">
                  {item.description}
                </p>
              </CardContent>
            </Card>
          ))}
        </div>
      </section>

      {/* Live Completed ERP Projects */}
      <section className="space-y-4">
        <h2 className="font-display text-xl font-bold text-[#0F172A]">
          Published Client Projects
        </h2>

        {showcaseQuery.isLoading ? (
          <p className="text-sm text-[#64748B]">Loading completed projects...</p>
        ) : filtered.length === 0 ? (
          <Card className="border-[#E2E8F0]">
            <CardContent className="space-y-3 py-10 text-center">
              <FolderKanban className="mx-auto h-8 w-8 text-[#94A3B8]" />
              <p className="text-sm font-medium text-[#0F172A]">
                No additional live portal projects published yet.
              </p>
              <p className="text-xs text-[#64748B]">
                Projects marked as <strong>COMPLETED</strong> in the Projects workspace appear here automatically.
              </p>
              <div className="pt-2">
                <Link to="/ai-quotation">
                  <Button size="sm">Submit Project Enquiry</Button>
                </Link>
              </div>
            </CardContent>
          </Card>
        ) : (
          <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
            {filtered.map((p) => (
              <Card key={p.id} className="border-[#E2E8F0]">
                <CardHeader>
                  <div className="flex items-center justify-between gap-2">
                    <Badge variant="neutral">{p.projectCode}</Badge>
                    <Badge variant="success">
                      <CheckCircle2 className="mr-1 h-3 w-3" />
                      {p.status}
                    </Badge>
                  </div>
                  <CardTitle className="mt-2 text-lg">{p.projectName}</CardTitle>
                </CardHeader>
                <CardContent className="space-y-2 text-xs text-[#64748B]">
                  <p>Type: {p.projectType ?? "Custom Steel Fabrication"}</p>
                  {(p.expectedStart || p.expectedEnd) && (
                    <p>
                      Timeline: {p.expectedStart ?? "—"} to {p.expectedEnd ?? "—"}
                    </p>
                  )}
                </CardContent>
              </Card>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
