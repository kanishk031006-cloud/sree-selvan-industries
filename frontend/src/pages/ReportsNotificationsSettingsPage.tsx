import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { BarChart3, Bell, CheckCheck, Download, IndianRupee, Settings2, ShoppingCart, Warehouse } from "lucide-react";
import { notificationsApi, reportsApi, settingsApi } from "@/api/erpApi";
import { StatCard } from "@/components/dashboard/StatCard";
import { ChartCard } from "@/components/dashboard/ChartCard";
import { PageHeader } from "@/components/dashboard/PageHeader";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";

export function ReportsAdminPage() {
  const reportQuery = useQuery({
    queryKey: ["admin-reports-overview"],
    queryFn: () => reportsApi.overview(),
  });

  const data = reportQuery.data;

  const orderChart = Object.entries(data?.ordersByStatus ?? {}).map(([status, count]) => ({
    status,
    count,
  }));

  const stageChart = Object.entries(data?.workOrdersByStage ?? {}).map(([stage, count]) => ({
    stage,
    count,
  }));

  const handleExportCsv = () => {
    if (!data) return;
    const rows = [
      ["Metric", "Value"],
      ["Total Customers", String(data.totalCustomers)],
      ["Total Products", String(data.totalProducts)],
      ["Total Raw Materials", String(data.totalRawMaterials)],
      ["Low Stock Alerts", String(data.lowStockMaterialsCount)],
      ["Raw Material Inventory Value (INR)", String(data.rawMaterialInventoryValue)],
      ["Total Quotations", String(data.totalQuotations)],
      ["Approved Quotations", String(data.approvedQuotations)],
      ["Total Orders", String(data.totalOrders)],
      ["Active Work Orders", String(data.activeWorkOrders)],
      ["Total Deliveries", String(data.totalDeliveries)],
      ["Total Billed Revenue (INR)", String(data.totalBilledRevenue)],
      ["Total GST Collected (INR)", String(data.totalGstCollected)],
      ["Total Collected Payments (INR)", String(data.totalCollectedPayments)],
      ["Outstanding Receivables (INR)", String(data.outstandingReceivables)],
    ];
    const csv = rows.map((r) => r.join(",")).join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "sree-selvan-erp-report.csv";
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Reports & Business Analytics"
        description="Live financial revenue, GST totals, inventory valuation, and order/production breakdowns."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Reports" },
        ]}
        actions={
          <Button size="sm" variant="outline" onClick={handleExportCsv} disabled={!data}>
            <Download className="mr-1.5 h-4 w-4" /> Export CSV
          </Button>
        }
      />

      {data && (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard
              title="Billed Revenue"
              value={`₹${data.totalBilledRevenue.toLocaleString("en-IN")}`}
              subtitle={`GST ₹${data.totalGstCollected.toLocaleString("en-IN")}`}
              icon={IndianRupee}
              tone="orange"
            />
            <StatCard
              title="Payments Collected"
              value={`₹${data.totalCollectedPayments.toLocaleString("en-IN")}`}
              subtitle={`Receivables ₹${data.outstandingReceivables.toLocaleString("en-IN")}`}
              icon={BarChart3}
              tone="success"
            />
            <StatCard
              title="Inventory Valuation"
              value={`₹${data.rawMaterialInventoryValue.toLocaleString("en-IN")}`}
              subtitle={`${data.lowStockMaterialsCount} low stock • ${data.totalRawMaterials} materials`}
              icon={Warehouse}
              tone="default"
            />
            <StatCard
              title="Orders & Quotations"
              value={data.totalOrders}
              subtitle={`${data.approvedQuotations}/${data.totalQuotations} quotes approved`}
              icon={ShoppingCart}
              tone="warning"
            />
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <ChartCard title="Orders by Status" description="Real-time order pipeline distribution">
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height={256}>
                  <BarChart data={orderChart}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                    <XAxis dataKey="status" tick={{ fontSize: 10 }} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="count" fill="#F97316" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </ChartCard>

            <ChartCard title="Work Orders by Fabrication Stage" description="Active workshop bottleneck visibility">
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height={256}>
                  <BarChart data={stageChart}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                    <XAxis dataKey="stage" tick={{ fontSize: 9 }} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="count" fill="#2563EB" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </ChartCard>
          </div>
        </>
      )}
    </div>
  );
}

export function NotificationsCenterPage() {
  const queryClient = useQueryClient();
  const notifQuery = useQuery({
    queryKey: ["notifications-center"],
    queryFn: () => notificationsApi.list(),
  });

  const markReadMut = useMutation({
    mutationFn: (id: string) => notificationsApi.markRead(id),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["notifications-center"] }),
  });

  const markAllMut = useMutation({
    mutationFn: () => notificationsApi.markAllRead(),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["notifications-center"] }),
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Notification Center"
        description="Real-time quotations, orders, production QC, payment receipts, and dispatch alerts."
        actions={
          <Button
            size="sm"
            variant="outline"
            disabled={markAllMut.isPending || (notifQuery.data?.unreadCount ?? 0) === 0}
            onClick={() => markAllMut.mutate()}
          >
            <CheckCheck className="mr-1.5 h-4 w-4" /> Mark All Read ({notifQuery.data?.unreadCount ?? 0})
          </Button>
        }
      />

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Bell className="h-4 w-4 text-[#F97316]" />
            Alerts Feed ({notifQuery.data?.items.length ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent className="divide-y divide-[#E2E8F0]">
          {(notifQuery.data?.items ?? []).length === 0 ? (
            <p className="py-6 text-sm text-[#64748B]">No notifications recorded yet.</p>
          ) : (
            notifQuery.data!.items.map((n) => (
              <div key={n.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-xs">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-[#0F172A]">{n.title}</span>
                    <Badge variant={n.read ? "neutral" : "default"}>{n.category}</Badge>
                    {!n.read && <Badge variant="warning">Unread</Badge>}
                  </div>
                  <p className="mt-1 text-[#475569]">{n.message}</p>
                </div>
                {!n.read && (
                  <Button size="sm" variant="outline" onClick={() => markReadMut.mutate(n.id)}>
                    Mark Read
                  </Button>
                )}
              </div>
            ))
          )}
        </CardContent>
      </Card>
    </div>
  );
}

export function SystemSettingsAdminPage() {
  const queryClient = useQueryClient();
  const settingsQuery = useQuery({
    queryKey: ["admin-system-settings"],
    queryFn: () => settingsApi.list(),
  });
  const [edits, setEdits] = useState<Record<string, string>>({});
  const [newKey, setNewKey] = useState("");
  const [newValue, setNewValue] = useState("");

  const updateMut = useMutation({
    mutationFn: ({ key, value }: { key: string; value: string }) => settingsApi.update(key, value),
    onSuccess: () => {
      setNewKey("");
      setNewValue("");
      void queryClient.invalidateQueries({ queryKey: ["admin-system-settings"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Company & System Settings"
        description="Configure GST number, branding, currency, and ERP defaults."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Settings" },
        ]}
      />

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Settings2 className="h-4 w-4 text-[#2563EB]" />
            Configurable Keys ({settingsQuery.data?.length ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          {(settingsQuery.data ?? []).map((s) => (
            <div key={s.key} className="grid grid-cols-1 gap-2 rounded border border-[#E2E8F0] p-3 sm:grid-cols-5 sm:items-center">
              <div className="sm:col-span-2">
                <p className="font-mono text-xs font-semibold text-[#0F172A]">{s.key}</p>
                <p className="text-[11px] text-[#64748B]">{s.description ?? s.category}</p>
              </div>
              <Input
                value={edits[s.key] ?? s.value}
                onChange={(e) => setEdits((prev) => ({ ...prev, [s.key]: e.target.value }))}
                className="sm:col-span-2"
              />
              <Button
                size="sm"
                variant="outline"
                onClick={() => updateMut.mutate({ key: s.key, value: edits[s.key] ?? s.value })}
              >
                Save
              </Button>
            </div>
          ))}

          <form
            onSubmit={(e) => {
              e.preventDefault();
              updateMut.mutate({ key: newKey, value: newValue });
            }}
            className="grid grid-cols-1 gap-2 border-t border-[#E2E8F0] pt-4 sm:grid-cols-5"
          >
            <Input
              placeholder="Setting key (e.g. company.gstin)"
              value={newKey}
              onChange={(e) => setNewKey(e.target.value)}
              required
              className="sm:col-span-2"
            />
            <Input
              placeholder="Setting value"
              value={newValue}
              onChange={(e) => setNewValue(e.target.value)}
              required
              className="sm:col-span-2"
            />
            <Button size="sm" disabled={updateMut.isPending}>
              Add / Upsert Setting
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
