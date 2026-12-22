import { Info } from "lucide-react";
import { cn } from "@shared/utils/cn";

export function PriceDisclaimer({
  variant = "light",
  className,
}: {
  variant?: "light" | "dark";
  className?: string;
}) {
  return (
    <div
      role="note"
      className={cn(
        "flex items-start gap-2.5 rounded-lg border px-3.5 py-2.5 text-xs leading-relaxed",
        variant === "dark"
          ? "border-amber-400/35 bg-amber-500/15 text-amber-100 backdrop-blur-md"
          : "border-amber-200 bg-amber-50/90 text-amber-950",
        className
      )}
    >
      <Info
        className={cn(
          "mt-0.5 h-4 w-4 shrink-0",
          variant === "dark" ? "text-amber-300" : "text-[#D97706]"
        )}
      />
      <p>
        <strong className={variant === "dark" ? "text-amber-200" : "text-amber-950"}>
          Price Disclaimer:
        </strong>{" "}
        Steel moves with the market — prices are subject to change over time based on live MS/SS material rates, custom design changes, and final site measurements. Quoted rates are locked only upon formal approval.
      </p>
    </div>
  );
}
