import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { FolderKanban, Plus, Search } from "lucide-react";
import { customersApi, projectsApi } from "@shared/api/phase2Api";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import type { ProjectSummary } from "@shared/types/api";

export function ProjectsWorkspacePage({ isCustomerPortal = false }: { isCustomerPortal?: boolean }) {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [showCreate, setShowCreate] = useState(false);

  const [customerId, setCustomerId] = useState("");
  const [projectName, setProjectName] = useState("");
  const [projectType, setProjectType] = useState("");
  const [siteEngineer, setSiteEngineer] = useState("");
  const [sitePhone, setSitePhone] = useState("");

  const projectsQuery = useQuery({
    queryKey: ["projects", search],
    queryFn: () => projectsApi.list({ search: search || undefined, page: 0, size: 25 }),
  });

  const customersQuery = useQuery({
    queryKey: ["customers-dropdown"],
    queryFn: () => customersApi.list({ page: 0, size: 50 }),
    enabled: !isCustomerPortal && showCreate,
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

  const items: ProjectSummary[] = projectsQuery.data?.items ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        title={isCustomerPortal ? "My Construction Projects" : "Customer Construction Projects"}
        description="Track multi-site contractor, civil engineer, and residential fabrication workspaces."
        actions={
          <Button onClick={() => setShowCreate((v) => !v)} size="sm">
            <Plus className="mr-1.5 h-4 w-4" />
            {showCreate ? "Close Form" : "New Project"}
          </Button>
        }
      />

      {showCreate && (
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
        <CardHeader className="flex flex-row items-center justify-between gap-4">
          <CardTitle className="flex items-center gap-2 text-base">
            <FolderKanban className="h-4 w-4 text-[#2563EB]" />
            Projects ({projectsQuery.data?.totalElements ?? 0})
          </CardTitle>
          <div className="relative w-64">
            <Search className="absolute left-2.5 top-2.5 h-4 w-4 text-[#94A3B8]" />
            <Input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search project or code..."
              className="pl-8"
            />
          </div>
        </CardHeader>
        <CardContent>
          {projectsQuery.isError ? (
            <p className="text-sm text-[#DC2626]">Sign in to view projects.</p>
          ) : items.length === 0 ? (
            <p className="text-sm text-[#64748B]">No projects found.</p>
          ) : (
            <div className="divide-y divide-[#E2E8F0]">
              {items.map((p) => (
                <div key={p.id} className="flex flex-wrap items-center justify-between gap-4 py-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-[#0F172A]">{p.projectName}</span>
                      <Badge variant="neutral">{p.projectCode}</Badge>
                    </div>
                    <p className="text-xs text-[#64748B]">
                      {p.customerName}
                      {p.projectType ? ` • ${p.projectType}` : ""}
                      {p.siteEngineer ? ` • Site: ${p.siteEngineer}` : ""}
                    </p>
                  </div>
                  <Badge variant="default">{p.status}</Badge>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
