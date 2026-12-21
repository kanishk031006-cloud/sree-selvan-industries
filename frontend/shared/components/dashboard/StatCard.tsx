import type { LucideIcon } from "lucide-react";
import { Card, CardContent } from "@shared/components/ui/card";
import { cn } from "@shared/utils/cn";

interface StatCardProps {
  title: string;
  value: string | number;
  subtitle?: string;
  icon: LucideIcon;
  tone?: "default" | "orange" | "success" | "warning" | "error";
}

const TONE_CLASSES: Record<NonNullable<StatCardProps["tone"]>, string> = {
  default: "bg-slate-100 text-[#1E293B]",
  orange: "bg-orange-50 text-[#F97316]",
  success: "bg-green-50 text-[#16A34A]",
  warning: "bg-amber-50 text-[#F59E0B]",
  error: "bg-red-50 text-[#DC2626]",
};

export function StatCard({
  title,
  value,
  subtitle,
  icon: Icon,
  tone = "default",
}: StatCardProps) {
  return (
    <Card className="transition-shadow hover:shadow-elevated">
      <CardContent className="p-5">
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0">
            <p className="text-xs font-semibold uppercase tracking-wider text-[#475569]">
              {title}
            </p>
            <p className="mt-2 font-display text-2xl font-extrabold text-[#171717] tabular-nums">
              {value}
            </p>
            {subtitle && (
              <p className="mt-1 text-xs text-[#475569] truncate">{subtitle}</p>
            )}
          </div>
          <div
            className={cn(
              "flex h-10 w-10 shrink-0 items-center justify-center rounded-lg",
              TONE_CLASSES[tone]
            )}
          >
            <Icon className="h-5 w-5" />
          </div>
        </div>
      </CardContent>
    </Card>
  );
}
