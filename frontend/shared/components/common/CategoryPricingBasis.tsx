import { Badge } from "@shared/components/ui/badge";
import { cn } from "@shared/utils/cn";

export interface CategoryPricingBasisItem {
  key: "GRILL" | "STAIRCASE" | "COMPOUND_GATE" | "TRUSS_WORK";
  category: string;
  unitLabel: string;
  summary: string;
  aiPromptSample: string;
}

export const CATEGORY_PRICING_BASIS: CategoryPricingBasisItem[] = [
  {
    key: "GRILL",
    category: "Grill",
    unitLabel: "Kg",
    summary: "Window & balcony safety grills billed by steel weight (Kg).",
    aiPromptSample: "Need 4 MS window safety grills of 5x4 ft (approx 190 kg total) in Erode with primer",
  },
  {
    key: "STAIRCASE",
    category: "Staircase",
    unitLabel: "Step Rate",
    summary: "MS & structural staircases billed on a per-step fabrication rate.",
    aiPromptSample: "Need a 14-step MS staircase 14x3.5 ft with powder coating and installation in Erode",
  },
  {
    key: "COMPOUND_GATE",
    category: "Compound Gate",
    unitLabel: "Sq.ft. + Kg",
    summary: "Compound & entrance gates billed by area (Sq.ft.) plus steel weight (Kg).",
    aiPromptSample: "Need a 12x6 ft MS compound gate with powder coating and installation in Erode",
  },
  {
    key: "TRUSS_WORK",
    category: "Truss Work",
    unitLabel: "Sq.ft. Rate + Kg",
    summary: "Roofing trusses & sheds billed by span area (Sq.ft. rate) plus weight (Kg).",
    aiPromptSample: "Need a 30x20 ft structural steel roof truss work with primer in Erode",
  },
];

export function CategoryPricingBasisGrid({
  compact = false,
  className,
}: {
  compact?: boolean;
  className?: string;
}) {
  return (
    <div
      className={cn(
        "grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-4",
        className
      )}
    >
      {CATEGORY_PRICING_BASIS.map((item) => (
        <div
          key={item.key}
          className={cn(
            "flex flex-col justify-between rounded-xl border border-slate-200 bg-white transition-colors hover:border-orange-300",
            compact ? "p-3" : "p-4"
          )}
        >
          <div className="flex items-center justify-between gap-2">
            <span className="font-display text-sm font-bold text-[#171717]">
              {item.category}
            </span>
            <Badge variant="default" className="shrink-0">
              {item.unitLabel}
            </Badge>
          </div>
          {!compact && (
            <p className="mt-1.5 text-xs leading-relaxed text-[#475569]">
              {item.summary}
            </p>
          )}
        </div>
      ))}
    </div>
  );
}
