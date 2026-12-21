import type { ReactNode } from "react";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@shared/components/ui/card";

interface ChartCardProps {
  title: string;
  description?: string;
  children: ReactNode;
  rightSlot?: ReactNode;
}

export function ChartCard({
  title,
  description,
  children,
  rightSlot,
}: ChartCardProps) {
  return (
    <Card>
      <CardHeader className="flex flex-row items-start justify-between gap-4 space-y-0">
        <div>
          <CardTitle>{title}</CardTitle>
          {description && (
            <CardDescription className="mt-1">{description}</CardDescription>
          )}
        </div>
        {rightSlot}
      </CardHeader>
      <CardContent>{children}</CardContent>
    </Card>
  );
}
