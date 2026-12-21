import { Hammer } from "lucide-react";
import { EmptyState } from "@/components/common/EmptyState";
import { PageHeader } from "@/components/dashboard/PageHeader";

export function PortalModuleStubPage({
  title,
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
        title={`${title} — Coming Soon`}
        description="This section is being prepared. You will be able to manage your workflow here once it goes live."
      />
    </div>
  );
}
