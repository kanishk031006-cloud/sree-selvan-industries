import { Badge, type BadgeProps } from "@/components/ui/badge";

const STATUS_MAP: Record<
  string,
  { variant: BadgeProps["variant"]; label?: string }
> = {
  OPERATIONAL: { variant: "success", label: "Operational" },
  UP: { variant: "success", label: "Database Connected" },
  COMPLETED: { variant: "success", label: "Completed" },
  APPROVED: { variant: "success", label: "Approved" },
  DELIVERED: { variant: "success", label: "Delivered" },
  PAID: { variant: "success", label: "Paid" },
  IN_PROGRESS: { variant: "warning", label: "In Progress" },
  PENDING: { variant: "warning", label: "Pending" },
  PENDING_MANAGER_APPROVAL: { variant: "warning", label: "Pending Approval" },
  PLANNED: { variant: "neutral", label: "Planned" },
  DOWN: { variant: "error", label: "Disconnected" },
  DEGRADED: { variant: "error", label: "Degraded" },
  REJECTED: { variant: "error", label: "Rejected" },
};

export function StatusBadge({ status }: { status: string }) {
  const normalized = status.toUpperCase();
  const mapped = STATUS_MAP[normalized] ?? {
    variant: "neutral" as const,
    label: status.replaceAll("_", " "),
  };

  return (
    <Badge variant={mapped.variant}>
      <span className="h-1.5 w-1.5 rounded-full bg-current" aria-hidden="true" />
      {mapped.label ?? status}
    </Badge>
  );
}
