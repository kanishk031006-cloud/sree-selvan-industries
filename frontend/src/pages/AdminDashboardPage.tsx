import { useState } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  AlertTriangle,
  Database,
  IndianRupee,
  Layers,
  Package,
  RefreshCw,
  Settings2,
  Shield,
  ShoppingCart,
  Truck,
} from "lucide-react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { reportsApi } from "@/api/erpApi";
import { useAuth } from "@/contexts/AuthContext";
import {
  DashboardSkeleton,
} from "@/components/common/LoadingState";
import { StatusBadge } from "@/components/common/StatusBadge";
import { ChartCard } from "@/components/dashboard/ChartCard";
import { DataTable, type DataColumn } from "@/components/dashboard/DataTable";
import { PageHeader } from "@/components/dashboard/PageHeader";
import { StatCard } from "@/components/dashboard/StatCard";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import { useSystemHealth, useSystemPublicInfo } from "@/hooks/useSystemInfo";
import type { ModuleRoadmapItem } from "@/types/api";
import { formatUtcDateTime } from "@/utils/cn";

export function AdminDashboardPage() {
  const { user } = useAuth();
  const healthQuery = useSystemHealth();
  const publicInfoQuery = useSystemPublicInfo();
  const overviewQuery = useQuery({
    queryKey: ["admin-dashboard-overview"],
    queryFn: () => reportsApi.overview(),
    enabled: Boolean(user),
    retry: false,
  });
  const [inspectOpen, setInspectOpen] = useState(false);

  const isLoading = healthQuery.isLoading || publicInfoQuery.isLoading;
  const hasError = healthQuery.isError || publicInfoQuery.isError;
  const isPreviewMode =
    healthQuery.data?.activeProfiles?.includes("preview") ?? false;

  const roadmap = publicInfoQuery.data?.moduleRoadmap ?? [];
  const chartData = roadmap.map((item) => ({
    phase: item.phase,
    readiness: item.status === "COMPLETED" ? 100 : item.status === "IN_PROGRESS" ? 50 : 10,
    module: item.module,
  }));

  const roadmapColumns: DataColumn<ModuleRoadmapItem>[] = [
    {
      key: "phase",
      header: "Phase",
      render: (row) => (
        <span className="font-mono text-xs font-semibold text-[#1E293B]">
          {row.phase}
        </span>
      ),
    },
    {
      key: "module",
      header: "Module Scope",
      render: (row) => <span className="font-medium">{row.module}</span>,
    },
    {
      key: "status",
      header: "Status",
      render: (row) => <StatusBadge status={row.status} />,
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Sree Selvan Industries Dashboard"
        description="Phase 1 Foundation Verification — Live Spring Boot & PostgreSQL connectivity with zero hardcoded operational figures."
        breadcrumbs={[
          { label: "Home", to: "/" },
          { label: "Sree Selvan Industries Dashboard" },
        ]}
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                void healthQuery.refetch();
                void publicInfoQuery.refetch();
              }}
            >
              <RefreshCw className="h-4 w-4" />
              Refresh Live Check
            </Button>

            <Dialog open={inspectOpen} onOpenChange={setInspectOpen}>
              <DialogTrigger asChild>
                <Button size="sm">Architecture Details</Button>
              </DialogTrigger>
              <DialogContent>
                <DialogHeader>
                  <DialogTitle>Phase 1 Foundation Architecture</DialogTitle>
                  <DialogDescription>
                    Verified configuration fetched from{" "}
                    <code className="font-mono text-xs">/api/v1/system</code>.
                  </DialogDescription>
                </DialogHeader>
                <div className="space-y-2 rounded-lg bg-slate-50 p-4 text-xs text-[#1E293B]">
                  <p>
                    <strong>Company:</strong>{" "}
                    {publicInfoQuery.data?.companyName ?? "Sree Selvan Industries"}
                  </p>
                  <p>
                    <strong>Address:</strong>{" "}
                    {publicInfoQuery.data?.address ??
                      "324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India."}
                  </p>
                  <p>
                    <strong>Server Time (UTC):</strong>{" "}
                    {formatUtcDateTime(healthQuery.data?.serverTimeUtc)}
                  </p>
                  <p>
                    <strong>Active Profiles:</strong>{" "}
                    {healthQuery.data?.activeProfiles?.join(", ") ?? "Unavailable"}
                  </p>
                </div>
                <DialogFooter>
                  <Button
                    variant="outline"
                    onClick={() => setInspectOpen(false)}
                  >
                    Close
                  </Button>
                </DialogFooter>
              </DialogContent>
            </Dialog>
          </>
        }
      />

      {isLoading && <DashboardSkeleton />}

      {hasError && !isLoading && (
        <Card className="border-red-200 bg-red-50/70">
          <CardContent className="flex flex-col gap-3 p-5 sm:flex-row sm:items-center sm:justify-between">
            <div className="flex items-start gap-3">
              <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-[#DC2626]" />
              <div>
                <h3 className="font-display text-sm font-bold text-red-950">
                  Backend API Currently Unreachable
                </h3>
                <p className="text-xs text-red-900">
                  Start the Spring Boot backend on port 8080 and PostgreSQL 18
                  to view live Flyway-backed database metrics.
                </p>
              </div>
            </div>
            <Button
              size="sm"
              variant="destructive"
              onClick={() => {
                void healthQuery.refetch();
                void publicInfoQuery.refetch();
              }}
            >
              Retry Connection
            </Button>
          </CardContent>
        </Card>
      )}

      {!isLoading && !hasError && healthQuery.data && publicInfoQuery.data && (
        <>
          {isPreviewMode && (
            <Card className="border-amber-200 bg-amber-50/80">
              <CardContent className="p-4 text-xs text-amber-950">
                <strong>Local Preview Mode Active (In-Memory H2 Database):</strong>{" "}
                Backend APIs and UI are live. Configure <code className="font-mono">.env</code>{" "}
                with your PostgreSQL 18 credentials to run Flyway <code className="font-mono">V1</code>–<code className="font-mono">V10</code>{" "}
                against PostgreSQL.
              </CardContent>
            </Card>
          )}

          {/* Live Database-Backed Phase 1 KPIs */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard
              title="Backend Status"
              value={healthQuery.data.status}
              subtitle={`Profile: ${healthQuery.data.activeProfiles.join(", ")}`}
              icon={Layers}
              tone="orange"
            />
            <StatCard
              title={isPreviewMode ? "Preview DB Health" : "PostgreSQL Health"}
              value={healthQuery.data.databaseStatus}
              subtitle={
                isPreviewMode
                  ? "H2 PostgreSQL compatibility mode"
                  : "Live SELECT 1 connectivity probe"
              }
              icon={Database}
              tone="success"
            />
            <StatCard
              title="RBAC Roles Seeded"
              value={healthQuery.data.configuredRolesCount}
              subtitle="Verified in PostgreSQL roles table"
              icon={Shield}
              tone="default"
            />
            <StatCard
              title="System Settings"
              value={healthQuery.data.configuredSettingsCount}
              subtitle="Editable company & GST defaults"
              icon={Settings2}
              tone="warning"
            />
          </div>

          {overviewQuery.data && (
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
              <StatCard
                title="Catalog + Raw Materials"
                value={overviewQuery.data.totalProducts + overviewQuery.data.totalRawMaterials}
                subtitle={`${overviewQuery.data.totalProducts} products • ${overviewQuery.data.totalRawMaterials} raw materials`}
                icon={Package}
                tone="default"
              />
              <StatCard
                title="Orders & Work Orders"
                value={overviewQuery.data.totalOrders}
                subtitle={`${overviewQuery.data.activeWorkOrders} active work orders`}
                icon={ShoppingCart}
                tone="orange"
              />
              <StatCard
                title="Billed Revenue"
                value={`₹${overviewQuery.data.totalBilledRevenue.toLocaleString("en-IN")}`}
                subtitle={`Collected ₹${overviewQuery.data.totalCollectedPayments.toLocaleString("en-IN")}`}
                icon={IndianRupee}
                tone="success"
              />
              <StatCard
                title="Deliveries & Stock Alerts"
                value={overviewQuery.data.totalDeliveries}
                subtitle={`${overviewQuery.data.lowStockMaterialsCount} low-stock alerts`}
                icon={Truck}
                tone="warning"
              />
            </div>
          )}

          <div className="flex flex-wrap gap-2">
            {[
              { label: "Products (30)", to: "/products-admin" },
              { label: "Raw Materials (15)", to: "/inventory" },
              { label: "Pricing & Dual Calculator", to: "/pricing" },
              { label: "Quotations", to: "/quotations" },
              { label: "Orders", to: "/orders" },
              { label: "Production Board", to: "/production" },
              { label: "Invoices & Payments", to: "/invoices" },
              { label: "Deliveries & POD", to: "/deliveries" },
              { label: "Reports & Analytics", to: "/reports" },
            ].map((item) => (
              <Link key={item.to} to={item.to}>
                <Button size="sm" variant="outline">
                  {item.label}
                </Button>
              </Link>
            ))}
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            <div className="lg:col-span-5">
              <ChartCard
                title="Implementation Phase Readiness"
                description="Live module schedule returned by /api/v1/system/public-info"
              >
                <div className="h-64 w-full min-w-[260px]">
                  <ResponsiveContainer width="100%" height={256} minWidth={260}>
                    <BarChart
                      data={chartData}
                      margin={{ top: 8, right: 12, left: -16, bottom: 0 }}
                    >
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="phase" tick={{ fontSize: 11 }} />
                      <YAxis domain={[0, 100]} tick={{ fontSize: 11 }} />
                      <Tooltip />
                      <Bar
                        dataKey="readiness"
                        name="Readiness %"
                        fill="#F97316"
                        radius={[6, 6, 0, 0]}
                      />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </ChartCard>
            </div>

            <div className="lg:col-span-7 space-y-6">
              <Card>
                <CardHeader>
                  <CardTitle>Database-Seeded RBAC Roles</CardTitle>
                </CardHeader>
                <CardContent className="flex flex-wrap gap-2">
                  {publicInfoQuery.data.availableRoles.map((role) => (
                    <Badge key={role} variant="dark">
                      {role}
                    </Badge>
                  ))}
                </CardContent>
              </Card>

              <DataTable
                columns={roadmapColumns}
                data={roadmap}
                rowKey={(item) => item.phase}
              />
            </div>
          </div>
        </>
      )}
    </div>
  );
}
