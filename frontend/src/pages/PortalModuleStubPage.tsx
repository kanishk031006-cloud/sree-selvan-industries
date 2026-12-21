import { Hammer } from "lucide-react";
import { EmptyState } from "@/components/common/EmptyState";
import { PageHeader } from "@/components/dashboard/PageHeader";

export function PortalModuleStubPage({
  title,
  phase,
  description,
  portalHome,
  portalLabel,
}: {
  title: string;
  phase: string;
  description: string;
  portalHome: string;
  portalLabel: string;
}) {
  return (
    <div className="space-y-6">
      <PageHeader
        title={title}
        description={description}
        breadcrumbs={[
          { label: portalLabel, to: portalHome },
          { label: title },
        ]}
      />
      <EmptyState
        icon={Hammer}
        title={`${title} — Scheduled for ${phase}`}
        description="Relational tables, constraints, and API boundaries are provisioned in Phase 1. Business workflows and interactive CRUD operations will be implemented in this module's phase."
      />
    </div>
  );
}
