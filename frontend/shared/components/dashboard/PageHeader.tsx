import type { ReactNode } from "react";
import {
  BreadcrumbNav,
  type BreadcrumbItem,
} from "@shared/components/dashboard/BreadcrumbNav";

interface PageHeaderProps {
  title: string;
  description?: string;
  breadcrumbs?: BreadcrumbItem[];
  actions?: ReactNode;
}

export function PageHeader({
  title,
  description,
  breadcrumbs,
  actions,
}: PageHeaderProps) {
  return (
    <div className="flex flex-col gap-3 border-b border-slate-200/80 pb-5 sm:flex-row sm:items-center sm:justify-between">
      <div className="space-y-1.5">
        {breadcrumbs && breadcrumbs.length > 0 && (
          <BreadcrumbNav items={breadcrumbs} />
        )}
        <h1 className="font-display text-2xl font-extrabold tracking-tight text-[#171717]">
          {title}
        </h1>
        {description && (
          <p className="text-sm text-[#475569]">{description}</p>
        )}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2.5">{actions}</div>}
    </div>
  );
}
