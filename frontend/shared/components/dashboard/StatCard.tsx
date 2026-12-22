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
    <Card className="h-full overflow-hidden transition-shadow hover:shadow-elevated">
      <CardContent className="flex h-full flex-col justify-between p-5 pt-5 sm:p-5 sm:pt-5">
        <div className="flex items-center justify-between gap-3">
          <p className="min-w-0 text-xs font-semibold uppercase tracking-wider text-[#475569]">
            {title}
          </p>
          <div
            className={cn(
              "flex h-9 w-9 shrink-0 items-center justify-center rounded-lg",
              TONE_CLASSES[tone]
            )}
          >
            <Icon className="h-4 w-4" />
          </div>
        </div>
        <div className="mt-3 min-w-0">
          <p className="break-words font-display text-xl font-extrabold leading-tight tracking-tight text-[#171717] tabular-nums sm:text-[22px]">
            {value}
          </p>
          {subtitle && (
            <p className="mt-1.5 text-xs leading-snug text-[#475569]">
              {subtitle}
            </p>
          )}
        </div>
      </CardContent>
    </Card>
  );
}
