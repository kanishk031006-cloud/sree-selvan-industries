import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Search, UserCog } from "lucide-react";
import { employeesApi, usersApi } from "@shared/api/phase2Api";
import { useAuth } from "@shared/contexts/AuthContext";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import type { EmployeeSummary } from "@shared/types/api";

const STAFF_ROLES = ["ADMIN", "MANAGER", "PRODUCTION_SUPERVISOR", "ACCOUNTANT", "STOREKEEPER", "EMPLOYEE"];

export function EmployeesAdminPage() {
  const { user } = useAuth();
  const isOwner = Boolean(user?.roles?.includes("OWNER"));
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [showCreate, setShowCreate] = useState(false);

  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [roleCode, setRoleCode] = useState("EMPLOYEE");
  const [designation, setDesignation] = useState("Fabricator");
  const [department, setDepartment] = useState("Workshop");
  const [skillSet, setSkillSet] = useState("");

  const employeesQuery = useQuery({
    queryKey: ["employees", search],
    queryFn: () => employeesApi.list({ search: search || undefined, page: 0, size: 25 }),
  });

  const createStaffMutation = useMutation({
    mutationFn: () =>
      usersApi.createStaff({
        fullName,
        phone,
        email: email || undefined,
        password,
        roleCodes: [roleCode],
        createEmployeeProfile: true,
        designation,
        department,
        skillSet: skillSet || undefined,
      }),
    onSuccess: () => {
      setShowCreate(false);
      setFullName("");
      setPhone("");
      setEmail("");
      setPassword("");
      setSkillSet("");
      void queryClient.invalidateQueries({ queryKey: ["employees"] });
    },
  });

  const toggleAvailabilityMutation = useMutation({
    mutationFn: ({ id, available }: { id: string; available: boolean }) =>
      employeesApi.updateAvailability(id, available),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["employees"] });
    },
  });

  const items: EmployeeSummary[] = employeesQuery.data?.items ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Employees & Staff Provisioning"
        description="Manage workshop fabricators, welders, supervisors, access roles, and daily availability."
        actions={
          isOwner ? (
            <Button onClick={() => setShowCreate((v) => !v)} size="sm">
              <Plus className="mr-1.5 h-4 w-4" />
              {showCreate ? "Close Form" : "Provision Staff"}
            </Button>
          ) : undefined
        }
      />

      {!isOwner && (
        <Card className="border-amber-200 bg-amber-50/70">
          <CardContent className="p-4 text-xs text-amber-950">
            Only the <strong>Owner</strong> can create staff login IDs, assign roles, or issue passwords. Sign in with the Owner account to provision staff.
          </CardContent>
        </Card>
      )}

      {isOwner && showCreate && (
        <Card className="border-[#E2E8F0]">
          <CardHeader>
            <CardTitle className="text-base">Provision Internal Staff &amp; Employee Profile</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                createStaffMutation.mutate();
              }}
              className="grid grid-cols-1 gap-4 sm:grid-cols-3"
            >
              <div className="space-y-1.5">
                <Label htmlFor="empName">Full Name</Label>
                <Input id="empName" value={fullName} onChange={(e) => setFullName(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empPhone">Mobile Number</Label>
                <Input id="empPhone" value={phone} onChange={(e) => setPhone(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empEmail">Email (Optional)</Label>
                <Input id="empEmail" type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empPass">Initial Password</Label>
                <Input
                  id="empPass"
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  minLength={8}
                  required
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empRole">Role</Label>
                <select
                  id="empRole"
                  value={roleCode}
                  onChange={(e) => setRoleCode(e.target.value)}
                  className="h-9 w-full rounded-md border border-[#E2E8F0] bg-white px-3 text-sm"
                >
                  {STAFF_ROLES.map((r) => (
                    <option key={r} value={r}>
                      {r}
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empDesig">Designation</Label>
                <Input id="empDesig" value={designation} onChange={(e) => setDesignation(e.target.value)} required />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empDept">Department</Label>
                <Input id="empDept" value={department} onChange={(e) => setDepartment(e.target.value)} required />
              </div>
              <div className="space-y-1.5 sm:col-span-2">
                <Label htmlFor="empSkills">Skills (e.g. TIG Welding, Gate Fitting)</Label>
                <Input id="empSkills" value={skillSet} onChange={(e) => setSkillSet(e.target.value)} />
              </div>
              <div className="flex items-end sm:col-span-3">
                <Button type="submit" disabled={createStaffMutation.isPending}>
                  {createStaffMutation.isPending ? "Provisioning..." : "Create Staff Account"}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <Card className="border-[#E2E8F0]">
        <CardHeader className="flex flex-row items-center justify-between gap-4">
          <CardTitle className="flex items-center gap-2 text-base">
            <UserCog className="h-4 w-4 text-[#2563EB]" />
            Workshop Staff ({employeesQuery.data?.totalElements ?? 0})
          </CardTitle>
          <div className="relative w-64">
            <Search className="absolute left-2.5 top-2.5 h-4 w-4 text-[#94A3B8]" />
            <Input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search name, code, skill..."
              className="pl-8"
            />
          </div>
        </CardHeader>
        <CardContent>
          {employeesQuery.isError ? (
            <p className="text-sm text-[#DC2626]">
              Sign in with an Owner, Admin, Manager, or Supervisor account to view employees.
            </p>
          ) : items.length === 0 ? (
            <p className="text-sm text-[#64748B]">No employees found.</p>
          ) : (
            <div className="divide-y divide-[#E2E8F0]">
              {items.map((emp) => (
                <div key={emp.id} className="flex flex-wrap items-center justify-between gap-4 py-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-[#0F172A]">{emp.fullName}</span>
                      <Badge variant="neutral">{emp.employeeCode}</Badge>
                      {emp.roles.map((r) => (
                        <Badge key={r} variant="default">
                          {r}
                        </Badge>
                      ))}
                    </div>
                    <p className="text-xs text-[#64748B]">
                      {emp.designation} • {emp.department}
                      {emp.skillSet ? ` • ${emp.skillSet}` : ""}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge variant={emp.available ? "success" : "warning"}>
                      {emp.available ? "Available" : "Unavailable"}
                    </Badge>
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() =>
                        toggleAvailabilityMutation.mutate({ id: emp.id, available: !emp.available })
                      }
                    >
                      Toggle
                    </Button>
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
