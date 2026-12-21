import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CheckCircle2, ClipboardCheck, Factory, FileSpreadsheet, Layers, PackagePlus, ShoppingCart, UserCheck } from "lucide-react";
import { employeesApi } from "@shared/api/phase2Api";
import { inventoryApi } from "@shared/api/phase3Api";
import { invoicesApi, ordersApi, productionApi } from "@shared/api/erpApi";
import { StatusBadge } from "@shared/components/common/StatusBadge";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";
import { Input } from "@shared/components/ui/input";

const STAGES = [
  "ORDER_CONFIRMED",
  "MATERIAL_PREPARATION",
  "CUTTING",
  "WELDING",
  "FINISHING",
  "QUALITY_CHECKING",
  "PRODUCTION_COMPLETED",
  "READY_FOR_DELIVERY",
];

export function OrdersAdminPage() {
  const queryClient = useQueryClient();
  const ordersQuery = useQuery({
    queryKey: ["admin-orders"],
    queryFn: () => ordersApi.list(),
  });
  const materialsQuery = useQuery({
    queryKey: ["admin-order-materials"],
    queryFn: () => inventoryApi.listMaterials({ page: 0, size: 30 }),
  });

  const [allocOrderId, setAllocOrderId] = useState<string | null>(null);
  const [allocMatId, setAllocMatId] = useState("");
  const [allocQty, setAllocQty] = useState("25");
  const [banner, setBanner] = useState<string | null>(null);

  const allocMut = useMutation({
    mutationFn: (orderId: string) =>
      ordersApi.allocateMaterial(orderId, {
        materialId: allocMatId,
        quantity: Number(allocQty),
        remarks: "Reserved for fabrication order",
      }),
    onSuccess: () => {
      setAllocOrderId(null);
      setBanner("Raw material allocated & deducted from available inventory.");
      void queryClient.invalidateQueries({ queryKey: ["admin-orders"] });
      void queryClient.invalidateQueries({ queryKey: ["materials"] });
    },
  });

  const statusMut = useMutation({
    mutationFn: ({ orderId, status }: { orderId: string; status: string }) =>
      ordersApi.updateStatus(orderId, status),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["admin-orders"] }),
  });

  const invoiceMut = useMutation({
    mutationFn: (orderId: string) => invoicesApi.generateFromOrder(orderId, { interStateIgst: false }),
    onSuccess: (inv) => {
      setBanner(`Generated GST Tax Invoice ${inv.invoiceNumber} (₹${inv.totalAmount})`);
      void queryClient.invalidateQueries({ queryKey: ["admin-invoices"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Orders & Raw Material Allocation"
        description="Track confirmed orders, allocate MS/SS stock from inventory, manage lifecycle status, and generate GST tax invoices."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Orders" },
        ]}
      />

      {banner && (
        <div className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-2.5 text-sm text-emerald-900">
          {banner}
        </div>
      )}

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <ShoppingCart className="h-4 w-4 text-[#F97316]" />
            Orders ({ordersQuery.data?.length ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          {ordersQuery.isLoading ? (
            <p className="text-sm text-[#64748B]">Loading orders...</p>
          ) : (ordersQuery.data ?? []).length === 0 ? (
            <p className="text-sm text-[#64748B]">No orders yet. Convert an approved quotation to create an order.</p>
          ) : (
            ordersQuery.data!.map((o) => (
              <div key={o.id} className="rounded-lg border border-[#E2E8F0] p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-semibold text-[#0F172A]">{o.orderNumber}</span>
                      <StatusBadge status={o.status} />
                      <Badge variant="neutral">Quote: {o.quotationNumber}</Badge>
                      {o.workOrderNumber && <Badge variant="default">WO: {o.workOrderNumber} ({o.progressPercent}%)</Badge>}
                    </div>
                    <p className="text-xs text-[#64748B] mt-1">
                      Customer: <strong>{o.customerName}</strong> • Stage: {o.workOrderStage} • Total:{" "}
                      <strong className="text-[#0F172A]">₹{o.totalAmount.toLocaleString("en-IN")}</strong>
                    </p>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => setAllocOrderId(allocOrderId === o.id ? null : o.id)}
                    >
                      <PackagePlus className="mr-1 h-3.5 w-3.5" /> Allocate Material
                    </Button>
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => statusMut.mutate({ orderId: o.id, status: "IN_PRODUCTION" })}
                    >
                      Start Production
                    </Button>
                    <Button size="sm" onClick={() => invoiceMut.mutate(o.id)}>
                      <FileSpreadsheet className="mr-1 h-3.5 w-3.5" /> Generate Invoice
                    </Button>
                  </div>
                </div>

                {allocOrderId === o.id && (
                  <div className="grid grid-cols-1 gap-2 rounded bg-[#F8FAFC] p-3 sm:grid-cols-4">
                    <select
                      value={allocMatId}
                      onChange={(e) => setAllocMatId(e.target.value)}
                      className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs sm:col-span-2"
                    >
                      <option value="">Select Raw Material...</option>
                      {(materialsQuery.data?.items ?? []).map((m) => (
                        <option key={m.id} value={m.id}>
                          {m.materialCode} — {m.name} (Avail: {m.availableStock} {m.unitOfMeasure})
                        </option>
                      ))}
                    </select>
                    <Input type="number" value={allocQty} onChange={(e) => setAllocQty(e.target.value)} placeholder="Qty" />
                    <Button
                      size="sm"
                      disabled={!allocMatId || allocMut.isPending}
                      onClick={() => allocMut.mutate(o.id)}
                    >
                      Reserve Stock
                    </Button>
                  </div>
                )}

                {o.allocations.length > 0 && (
                  <div className="flex flex-wrap gap-2 text-xs">
                    {o.allocations.map((a) => (
                      <Badge key={a.id} variant="neutral">
                        {a.materialName ?? a.materialCode}: {a.allocatedQty} allocated
                      </Badge>
                    ))}
                  </div>
                )}
              </div>
            ))
          )}
        </CardContent>
      </Card>
    </div>
  );
}

export function ProductionAdminPage() {
  const queryClient = useQueryClient();
  const workOrdersQuery = useQuery({
    queryKey: ["admin-work-orders"],
    queryFn: () => productionApi.listWorkOrders(),
  });
  const employeesQuery = useQuery({
    queryKey: ["admin-production-employees"],
    queryFn: () => employeesApi.list({ page: 0, size: 50 }),
  });

  const [selectedTaskWo, setSelectedTaskWo] = useState<string | null>(null);
  const [taskStage, setTaskStage] = useState("CUTTING");
  const [taskTitle, setTaskTitle] = useState("");
  const [assignTaskId, setAssignTaskId] = useState<string | null>(null);
  const [assignEmpId, setAssignEmpId] = useState("");
  const [updateWoId, setUpdateWoId] = useState<string | null>(null);
  const [updateStage, setUpdateStage] = useState("WELDING");
  const [updateNotes, setUpdateNotes] = useState("");
  const [qcRemarks, setQcRemarks] = useState("Dimensional & weld integrity verified");

  const refresh = () => void queryClient.invalidateQueries({ queryKey: ["admin-work-orders"] });

  const addTaskMut = useMutation({
    mutationFn: (woId: string) =>
      productionApi.addTask(woId, {
        stageName: taskStage,
        taskTitle,
        sequenceOrder: 2,
      }),
    onSuccess: () => {
      setTaskTitle("");
      setSelectedTaskWo(null);
      refresh();
    },
  });

  const assignMut = useMutation({
    mutationFn: (taskId: string) => productionApi.assignEmployee(taskId, assignEmpId),
    onSuccess: () => {
      setAssignTaskId(null);
      refresh();
    },
  });

  const taskStatusMut = useMutation({
    mutationFn: ({ taskId, status }: { taskId: string; status: string }) =>
      productionApi.updateTaskStatus(taskId, status),
    onSuccess: refresh,
  });

  const workUpdateMut = useMutation({
    mutationFn: (woId: string) =>
      productionApi.postWorkUpdate(woId, {
        stageName: updateStage,
        notes: updateNotes || `Moved workshop stage to ${updateStage}`,
      }),
    onSuccess: () => {
      setUpdateNotes("");
      setUpdateWoId(null);
      refresh();
    },
  });

  const qcMut = useMutation({
    mutationFn: ({ woId, result }: { woId: string; result: "PASSED" | "FAILED_REWORK" | "CONDITIONAL_PASS" }) =>
      productionApi.recordQc(woId, { result, remarks: qcRemarks }),
    onSuccess: refresh,
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Production Floor & Quality Control"
        description="Orchestrate 8-stage fabrication workflows, assign workshop employees, log progress updates, and record QC pass/rework."
        breadcrumbs={[
          { label: "Dashboard", to: "/dashboard" },
          { label: "Production Floor" },
        ]}
      />

      <div className="space-y-5">
        {(workOrdersQuery.data ?? []).map((wo) => (
          <Card key={wo.id} className="border-[#E2E8F0]">
            <CardHeader>
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <CardTitle className="flex items-center gap-2 text-base">
                    <Factory className="h-4 w-4 text-[#F97316]" />
                    {wo.workOrderNumber} — {wo.orderNumber} ({wo.customerName})
                  </CardTitle>
                  <p className="text-xs text-[#64748B] mt-1">
                    Current Stage: <strong>{wo.currentStage}</strong> • Completion: <strong>{wo.progressPercent}%</strong>
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <Button size="sm" variant="outline" onClick={() => setSelectedTaskWo(selectedTaskWo === wo.id ? null : wo.id)}>
                    + Add Task
                  </Button>
                  <Button size="sm" variant="outline" onClick={() => setUpdateWoId(updateWoId === wo.id ? null : wo.id)}>
                    <Layers className="mr-1 h-3.5 w-3.5" /> Update Stage
                  </Button>
                  <Button size="sm" onClick={() => qcMut.mutate({ woId: wo.id, result: "PASSED" })}>
                    <ClipboardCheck className="mr-1 h-3.5 w-3.5" /> Pass QC
                  </Button>
                </div>
              </div>
              <div className="mt-3 h-2 w-full overflow-hidden rounded-full bg-slate-100">
                <div
                  className="h-full rounded-full bg-[#F97316] transition-all"
                  style={{ width: `${wo.progressPercent}%` }}
                />
              </div>
            </CardHeader>
            <CardContent className="space-y-4">
              {selectedTaskWo === wo.id && (
                <div className="grid grid-cols-1 gap-2 rounded bg-[#F8FAFC] p-3 sm:grid-cols-4">
                  <select
                    value={taskStage}
                    onChange={(e) => setTaskStage(e.target.value)}
                    className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
                  >
                    {STAGES.map((s) => (
                      <option key={s} value={s}>{s}</option>
                    ))}
                  </select>
                  <Input
                    value={taskTitle}
                    onChange={(e) => setTaskTitle(e.target.value)}
                    placeholder="Task title (e.g. TIG Welding Frame)"
                    className="sm:col-span-2"
                  />
                  <Button size="sm" disabled={!taskTitle.trim()} onClick={() => addTaskMut.mutate(wo.id)}>
                    Save Task
                  </Button>
                </div>
              )}

              {updateWoId === wo.id && (
                <div className="grid grid-cols-1 gap-2 rounded bg-[#F8FAFC] p-3 sm:grid-cols-4">
                  <select
                    value={updateStage}
                    onChange={(e) => setUpdateStage(e.target.value)}
                    className="h-9 rounded-md border border-[#E2E8F0] bg-white px-2 text-xs"
                  >
                    {STAGES.map((s) => (
                      <option key={s} value={s}>{s}</option>
                    ))}
                  </select>
                  <Input
                    value={updateNotes}
                    onChange={(e) => setUpdateNotes(e.target.value)}
                    placeholder="Workshop notes..."
                    className="sm:col-span-2"
                  />
                  <Button size="sm" onClick={() => workUpdateMut.mutate(wo.id)}>
                    Post Progress
                  </Button>
                </div>
              )}

              <div className="space-y-2">
                <p className="text-xs font-semibold text-[#334155]">Workshop Tasks ({wo.tasks.length})</p>
                {wo.tasks.map((t) => (
                  <div key={t.id} className="flex flex-wrap items-center justify-between gap-2 rounded border border-[#E2E8F0] px-3 py-2 text-xs">
                    <div>
                      <span className="font-medium text-[#0F172A]">{t.taskTitle}</span>
                      <span className="ml-2 text-[#64748B]">[{t.stageName}]</span>
                      {t.assignedEmployeeName && (
                        <span className="ml-2 text-[#2563EB]">
                          Assigned: {t.assignedEmployeeName} ({t.assignedEmployeeCode})
                        </span>
                      )}
                    </div>
                    <div className="flex flex-wrap items-center gap-2">
                      <StatusBadge status={t.status} />
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => setAssignTaskId(assignTaskId === t.id ? null : t.id)}
                      >
                        <UserCheck className="mr-1 h-3 w-3" /> Assign
                      </Button>
                      {t.status !== "COMPLETED" && (
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => taskStatusMut.mutate({ taskId: t.id, status: "COMPLETED" })}
                        >
                          <CheckCircle2 className="mr-1 h-3 w-3" /> Complete
                        </Button>
                      )}
                    </div>
                    {assignTaskId === t.id && (
                      <div className="flex w-full gap-2 pt-2">
                        <select
                          value={assignEmpId}
                          onChange={(e) => setAssignEmpId(e.target.value)}
                          className="h-8 flex-1 rounded border border-[#E2E8F0] bg-white px-2 text-xs"
                        >
                          <option value="">Select Employee...</option>
                          {(employeesQuery.data?.items ?? []).map((emp) => (
                            <option key={emp.id} value={emp.id}>
                              {emp.fullName} — {emp.designation} ({emp.employeeCode})
                            </option>
                          ))}
                        </select>
                        <Button size="sm" disabled={!assignEmpId} onClick={() => assignMut.mutate(t.id)}>
                          Confirm
                        </Button>
                      </div>
                    )}
                  </div>
                ))}
              </div>

              <div className="grid grid-cols-1 gap-4 pt-1 text-xs sm:grid-cols-2">
                <div className="space-y-1">
                  <p className="font-semibold text-[#334155]">QC Checks &amp; Remarks</p>
                  <div className="flex gap-2 pb-1">
                    <Input value={qcRemarks} onChange={(e) => setQcRemarks(e.target.value)} placeholder="QC inspection remarks..." />
                    <Button size="sm" variant="destructive" onClick={() => qcMut.mutate({ woId: wo.id, result: "FAILED_REWORK" })}>
                      Rework
                    </Button>
                  </div>
                  {wo.inspections.map((ins) => (
                    <p key={ins.id} className="text-[#475569]">
                      • <strong>{ins.result}</strong> by {ins.inspectorName}: {ins.remarks}
                    </p>
                  ))}
                </div>
                <div className="space-y-1">
                  <p className="font-semibold text-[#334155]">Recent Floor Updates</p>
                  {wo.updates.slice(0, 4).map((u) => (
                    <p key={u.id} className="text-[#475569]">
                      • [{u.stageName}] {u.notes}
                    </p>
                  ))}
                </div>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>
    </div>
  );
}
