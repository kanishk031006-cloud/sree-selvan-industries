import { Link } from "react-router-dom";
import { cn } from "@shared/utils/cn";

interface BrandLogoProps {
  compact?: boolean;
  darkSurface?: boolean;
  singleLine?: boolean;
  to?: string;
  className?: string;
}

export function BrandLogo({
  compact = false,
  darkSurface = false,
  singleLine = false,
  to = "/",
  className,
}: BrandLogoProps) {
  return (
    <Link
      to={to}
      className={cn(
        "inline-flex items-center rounded-xl focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#F97316]",
        singleLine ? "min-w-0 sm:shrink-0 gap-2 min-[1440px]:gap-3" : "shrink-0 gap-2.5 sm:gap-3",
        className
      )}
    >
      <div
        className={cn(
          "flex shrink-0 items-center justify-center overflow-hidden",
          singleLine ? "h-8 w-8 min-[1440px]:h-9 min-[1440px]:w-9" : "h-10 w-10"
        )}
      >
        <img
          src="/images/ssi-logo.png"
          alt="Sree Selvan Industries"
          className="h-full w-full object-contain"
        />
      </div>
      {!compact && (
        <div className="flex min-w-0 flex-col leading-tight">
          <span
            className={cn(
              "font-display font-extrabold tracking-tight",
              singleLine
                ? "truncate text-[13px] min-[1260px]:text-sm min-[1440px]:text-[15px] whitespace-nowrap"
                : "text-base",
              darkSurface ? "text-white" : "text-[#171717]"
            )}
          >
            Sree Selvan Industries
          </span>
          <span
            className={cn(
              "font-medium",
              singleLine
                ? "truncate text-[9.5px] min-[1260px]:text-[10px] min-[1440px]:text-[11px] whitespace-nowrap"
                : "text-[11px]",
              darkSurface ? "text-slate-300" : "text-[#475569]"
            )}
          >
            Smart Steel Fabrication
          </span>
        </div>
      )}
    </Link>
  );
}
