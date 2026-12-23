import { ArrowRight } from "lucide-react";
import { Link } from "react-router-dom";
import { Badge } from "@shared/components/ui/badge";
import { cn } from "@shared/utils/cn";

export interface CategoryPricingBasisItem {
  key: "GRILL" | "STAIRCASE" | "COMPOUND_GATE" | "TRUSS_WORK";
  slug: "grill" | "staircase" | "compound-gate" | "truss-work";
  category: string;
  unitLabel: string;
  summary: string;
  image: string;
  aiPromptSample: string;
}

export const CATEGORY_PRICING_BASIS: CategoryPricingBasisItem[] = [
  {
    key: "GRILL",
    slug: "grill",
    category: "Grill",
    unitLabel: "Kg",
    summary: "Window & balcony safety grills billed by steel weight (Kg).",
    image: "/images/catalog/safety-grills.jpg",
    aiPromptSample: "Need 4 MS window safety grills of 5x4 ft (approx 190 kg total) in Erode with primer",
  },
  {
    key: "STAIRCASE",
    slug: "staircase",
    category: "Staircase",
    unitLabel: "Step Rate",
    summary: "MS & structural staircases billed on a per-step fabrication rate.",
    image: "/images/catalog/steel-staircase.jpg",
    aiPromptSample: "Need a 14-step MS staircase 14x3.5 ft with powder coating and installation in Erode",
  },
  {
    key: "COMPOUND_GATE",
    slug: "compound-gate",
    category: "Compound Gate",
    unitLabel: "Sq.ft. + Kg",
    summary: "Compound & entrance gates billed by area (Sq.ft.) plus steel weight (Kg).",
    image: "/images/catalog/ms-gate.jpg",
    aiPromptSample: "Need a 12x6 ft MS compound gate with powder coating and installation in Erode",
  },
  {
    key: "TRUSS_WORK",
    slug: "truss-work",
    category: "Truss Work",
    unitLabel: "Sq.ft. Rate + Kg",
    summary: "Roofing trusses & sheds billed by span area (Sq.ft. rate) plus weight (Kg).",
    image: "/images/catalog/steel-shed.jpg",
    aiPromptSample: "Need a 30x20 ft structural steel roof truss work with primer in Erode",
  },
];

export function CategoryPricingBasisGrid({
  compact = false,
  className,
  getHref,
}: {
  compact?: boolean;
  className?: string;
  getHref?: (item: CategoryPricingBasisItem) => string;
}) {
  return (
    <div
      className={cn(
        "grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-4",
        className
      )}
    >
      {CATEGORY_PRICING_BASIS.map((item) => {
        const cardClasses = cn(
          "group flex flex-col justify-between rounded-xl border border-slate-200 bg-white transition-all",
          getHref
            ? "cursor-pointer hover:-translate-y-0.5 hover:border-[#F97316] hover:bg-orange-50/40 hover:shadow-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#F97316]"
            : "hover:border-orange-300",
          compact ? "p-3" : "p-4"
        );
        const inner = (
          <>
            <div className="flex items-center justify-between gap-2">
              <span className="font-display text-sm font-bold text-[#171717] transition-colors group-hover:text-[#F97316]">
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
            {getHref && (
              <span
                className={cn(
                  "inline-flex items-center gap-1 text-[11px] font-semibold text-[#F97316]",
                  compact ? "mt-1.5" : "mt-3"
                )}
              >
                Share requirements
                <ArrowRight className="h-3 w-3 transition-transform group-hover:translate-x-0.5" />
              </span>
            )}
          </>
        );

        return getHref ? (
          <Link key={item.key} to={getHref(item)} className={cardClasses}>
            {inner}
          </Link>
        ) : (
          <div key={item.key} className={cardClasses}>
            {inner}
          </div>
        );
      })}
    </div>
  );
}
