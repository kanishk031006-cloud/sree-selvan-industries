import { Fragment } from "react";
import { Link } from "react-router-dom";
import { ChevronRight } from "lucide-react";

export interface BreadcrumbItem {
  label: string;
  to?: string;
}

export function BreadcrumbNav({ items }: { items: BreadcrumbItem[] }) {
  return (
    <nav aria-label="Breadcrumb" className="flex items-center gap-1.5 text-xs">
      {items.map((item, idx) => {
        const isLast = idx === items.length - 1;
        return (
          <Fragment key={item.label}>
            {idx > 0 && (
              <ChevronRight className="h-3.5 w-3.5 text-slate-400 shrink-0" />
            )}
            {item.to && !isLast ? (
              <Link
                to={item.to}
                className="font-medium text-[#475569] hover:text-[#F97316] transition-colors"
              >
                {item.label}
              </Link>
            ) : (
              <span
                className={
                  isLast
                    ? "font-semibold text-[#171717]"
                    : "font-medium text-[#475569]"
                }
              >
                {item.label}
              </span>
            )}
          </Fragment>
        );
      })}
    </nav>
  );
}
