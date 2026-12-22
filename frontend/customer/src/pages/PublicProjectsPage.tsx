import { useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ArrowRight, CheckCircle2, FolderKanban } from "lucide-react";
import { projectsApi } from "@shared/api/phase2Api";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";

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

  return (
    <div className="mx-auto max-w-6xl space-y-8 px-4 py-6 sm:py-10">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="max-w-2xl space-y-2">
          <Badge variant="default">Verified Works</Badge>
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A] sm:text-3xl">
            Completed Fabrication Projects
          </h1>
          <p className="text-sm text-[#64748B]">
            Residential gates, commercial buildings, and industrial structural fabrication delivered across Erode and
            Tamil Nadu.
          </p>
        </div>
        <div className="flex w-full flex-col gap-2.5 sm:w-auto sm:flex-row sm:gap-3">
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

      {showcaseQuery.isLoading ? (
        <p className="text-sm text-[#64748B]">Loading completed projects...</p>
      ) : filtered.length === 0 ? (
        <Card className="border-[#E2E8F0]">
          <CardContent className="space-y-3 py-10 text-center">
            <FolderKanban className="mx-auto h-8 w-8 text-[#94A3B8]" />
            <p className="text-sm font-medium text-[#0F172A]">
              No completed projects published to the public showcase yet.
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
    </div>
  );
}
