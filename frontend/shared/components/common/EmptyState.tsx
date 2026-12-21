import type { LucideIcon } from "lucide-react";
import { Inbox } from "lucide-react";
import { Button } from "@shared/components/ui/button";

interface EmptyStateProps {
  icon?: LucideIcon;
  title: string;
  description: string;
  actionLabel?: string;
  onAction?: () => void;
}

export function EmptyState({
  icon: Icon = Inbox,
  title,
  description,
  actionLabel,
  onAction,
}: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
      <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-slate-100 text-[#475569]">
        <Icon className="h-6 w-6" />
      </div>
      <h3 className="font-display text-base font-bold text-[#171717]">
        {title}
      </h3>
      <p className="mt-1.5 max-w-md text-sm text-[#475569]">{description}</p>
      {actionLabel && onAction && (
        <Button onClick={onAction} className="mt-5" size="sm">
          {actionLabel}
        </Button>
      )}
    </div>
  );
}
