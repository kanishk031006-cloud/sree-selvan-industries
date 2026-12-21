import { Info } from "lucide-react";

export function SampleDataBanner({
  title = "Sample Development Content Notice",
  message = "Product examples, material codes, and illustrative specifications shown during development are placeholders until confirmed by Sree Selvan Industries management.",
}: {
  title?: string;
  message?: string;
}) {
  return (
    <div className="flex items-start gap-3 rounded-lg border border-amber-200 bg-amber-50/90 px-4 py-3 text-sm text-amber-950">
      <Info className="mt-0.5 h-4 w-4 shrink-0 text-[#F59E0B]" />
      <div>
        <span className="font-semibold">{title}: </span>
        <span className="text-amber-900">{message}</span>
      </div>
    </div>
  );
}
