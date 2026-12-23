import { useState } from "react";
import { Link } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { FolderKanban, FolderPlus, Plus, Search } from "lucide-react";
import { customersApi, projectsApi } from "@shared/api/phase2Api";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import type { ProjectSummary } from "@shared/types/api";

const STATUS_OPTIONS: ProjectSummary["status"][] = [
  "PLANNING",
  "ACTIVE",
  "ON_HOLD",
  "COMPLETED",
  "CANCELLED",
];

function statusBadgeVariant(status: ProjectSummary["status"]): "default" | "success" | "warning" | "neutral" {
  if (status === "COMPLETED") return "success";
  if (status === "ON_HOLD" || status === "CANCELLED") return "warning";
  if (status === "PLANNING") return "neutral";
  return "default";
}

export function ProjectsWorkspacePage({
  isCustomerPortal = false,
  addProjectPath,
  allowStatusEdit = false,
}: {
  isCustomerPortal?: boolean;
  addProjectPath?: string;
  allowStatusEdit?: boolean;
}) {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<ProjectSummary["status"] | "">("");
  const [showCreate, setShowCreate] = useState(false);

  const [customerId, setCustomerId] = useState("");
  const [projectName, setProjectName] = useState("");
  const [projectType, setProjectType] = useState("");
  const [siteEngineer, setSiteEngineer] = useState("");
  const [sitePhone, setSitePhone] = useState("");

  const projectsQuery = useQuery({
    queryKey: ["projects", search, statusFilter],
    queryFn: () =>
      projectsApi.list({
        search: search || undefined,
        status: statusFilter || undefined,
        page: 0,
        size: 50,
      }),
  });

  const customersQuery = useQuery({
    queryKey: ["customers-dropdown"],
    queryFn: () => customersApi.list({ page: 0, size: 50 }),
    enabled: !isCustomerPortal && !addProjectPath && showCreate,
  });

  const createMutation = useMutation({
    mutationFn: () =>
      projectsApi.create({
        customerId: isCustomerPortal ? undefined : customerId,
        projectName,
        projectType: projectType || undefined,
        siteEngineer: siteEngineer || undefined,
        sitePhone: sitePhone || undefined,
      }),
    onSuccess: () => {
      setShowCreate(false);
      setProjectName("");
      setProjectType("");
      setSiteEngineer("");
      setSitePhone("");
      void queryClient.invalidateQueries({ queryKey: ["projects"] });
    },
  });

  const statusMutation = useMutation({
    mutationFn: ({
      project,
      nextStatus,
    }: {
      project: ProjectSummary;
      nextStatus: ProjectSummary["status"];
    }) =>
      projectsApi.update(project.id, {
        projectName: project.projectName,
        projectType: project.projectType ?? undefined,
        siteAddressId: project.siteAddressId ?? undefined,
        siteEngineer: project.siteEngineer ?? undefined,
        sitePhone: project.sitePhone ?? undefined,
        expectedStart: project.expectedStart ?? undefined,
        expectedEnd: project.expectedEnd ?? undefined,
        status: nextStatus,
        notes: project.notes ?? undefined,
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["projects"] });
    },
  });

  const items: ProjectSummary[] = projectsQuery.data?.items ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        title={isCustomerPortal ? "My Construction Projects" : "Customer Construction Projects"}
        description={
          isCustomerPortal
            ? "Track multi-site contractor, civil engineer, and residential fabrication workspaces."
            : "Manage online and manually entered offline projects. Projects marked Completed appear on the public website."
        }
        actions={
          addProjectPath ? (
            <Button size="sm" asChild>
              <Link to={addProjectPath}>
                <FolderPlus className="mr-1.5 h-4 w-4" />
                Add Offline Project
              </Link>
            </Button>
          ) : (
            <Button onClick={() => setShowCreate((v) => !v)} size="sm">
              <Plus className="mr-1.5 h-4 w-4" />
              {showCreate ? "Close Form" : "New Project"}
            </Button>
          )
        }
      />

      {!addProjectPath && showCreate && (
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-base">Create Project Workspace</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createMutation.mutate();
              }}
              className="grid grid-cols-1 gap-4 sm:grid-cols-2"
            >
              {!isCustomerPortal && (
                <div className="space-y-1.5 sm:col-span-2">
                  <Label htmlFor="prjCustomer">Customer</Label>
                  <select
                    id="prjCustomer"
                    value={customerId}
                    onChange={(e) => setCustomerId(e.target.value)}
                    required
                    className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                  >
                    <option value="">Select customer...</option>
                    {(customersQuery.data?.items ?? []).map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.fullName} ({c.customerCode})
                      </option>
                    ))}
                  </select>
                </div>
              )}
              <div className="space-y-1.5">
                <Label htmlFor="prjName">Project Name</Label>
                <Input id="prjName" value={projectName} onChange={(e) => setProjectName(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="prjType">Project Type</Label>
                <Input
                  id="prjType"
                  value={projectType}
                  onChange={(e) => setProjectType(e.target.value)}
                  placeholder="Apartment, Industrial Shed, Villa..."
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="prjEng">Site Engineer</Label>
                <Input id="prjEng" value={siteEngineer} onChange={(e) => setSiteEngineer(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="prjPhone">Site Contact Phone</Label>
                <Input id="prjPhone" value={sitePhone} onChange={(e) => setSitePhone(e.target.value)} />
              </div>
              <div className="sm:col-span-2">
                <Button type="submit" disabled={createMutation.isPending}>
                  {createMutation.isPending ? "Creating..." : "Create Project"}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <Card className="border-[#E2E8F0]">
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <CardTitle className="flex items-center gap-2 text-base">
            <FolderKanban className="h-4 w-4 text-[#2563EB]" />
            Projects ({projectsQuery.data?.totalElements ?? 0})
          </CardTitle>
          <div className="flex flex-wrap items-center gap-2">
            <select
              aria-label="Filter projects by status"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as ProjectSummary["status"] | "")}
              className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2.5 text-sm text-[#334155]"
            >
              <option value="">All Statuses</option>
              {STATUS_OPTIONS.map((st) => (
                <option key={st} value={st}>
                  {st.replace("_", " ")}
                </option>
              ))}
            </select>
            <div className="relative w-full sm:w-64">
              <Search className="absolute left-2.5 top-2.5 h-4 w-4 text-[#94A3B8]" />
              <Input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search project or code..."
                className="pl-8"
              />
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {projectsQuery.isError ? (
            <p className="text-sm text-[#DC2626]">Sign in to view projects.</p>
          ) : items.length === 0 ? (
            <div className="space-y-2 py-4 text-sm text-[#64748B]">
              <p>No projects found.</p>
              {addProjectPath && (
                <Button size="sm" variant="outline" asChild>
                  <Link to={addProjectPath}>
                    <FolderPlus className="mr-1.5 h-4 w-4" />
                    Add First Offline Project
                  </Link>
                </Button>
              )}
            </div>
          ) : (
            <div className="divide-y divide-[#E2E8F0]">
              {items.map((p) => (
                <div key={p.id} className="flex flex-wrap items-start justify-between gap-4 py-3.5">
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-medium text-[#0F172A]">{p.projectName}</span>
                      <Badge variant="neutral">{p.projectCode}</Badge>
                    </div>
                    <p className="text-xs text-[#64748B]">
                      {p.customerName}
                      {p.projectType ? ` • ${p.projectType}` : ""}
                      {p.siteEngineer ? ` • Site: ${p.siteEngineer}` : ""}
                      {p.sitePhone ? ` (${p.sitePhone})` : ""}
                    </p>
                    {(p.expectedStart || p.expectedEnd) && (
                      <p className="text-xs text-[#64748B]">
                        Timeline: {p.expectedStart ?? "TBD"} → {p.expectedEnd ?? "TBD"}
                      </p>
                    )}
                    {p.notes && (
                      <p className="max-w-2xl whitespace-pre-line text-xs text-[#475569]">
                        {p.notes}
                      </p>
                    )}
                  </div>
                  <div className="flex flex-wrap items-center gap-2">
                    {allowStatusEdit ? (
                      <select
                        aria-label={`Update status for ${p.projectName}`}
                        value={p.status}
                        disabled={statusMutation.isPending}
                        onChange={(e) =>
                          statusMutation.mutate({
                            project: p,
                            nextStatus: e.target.value as ProjectSummary["status"],
                          })
                        }
                        className="h-8 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs font-medium text-[#334155]"
                      >
                        {STATUS_OPTIONS.map((st) => (
                          <option key={st} value={st}>
                            {st.replace("_", " ")}
                          </option>
                        ))}
                      </select>
                    ) : null}
                    <Badge variant={statusBadgeVariant(p.status)}>
                      {p.status.replace("_", " ")}
                    </Badge>
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
