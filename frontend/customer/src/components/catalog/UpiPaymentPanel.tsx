import { ExternalLink } from "lucide-react";
import { Input } from "@shared/components/ui/input";
import { Label } from "@shared/components/ui/label";
import { buildGPayUrl } from "@/utils/upiPayment";

interface UpiPaymentPanelProps {
  amount: number;
  note?: string;
  utrRef: string;
  onUtrRefChange: (value: string) => void;
}

export function UpiPaymentPanel({
  amount,
  note,
  utrRef,
  onUtrRefChange,
}: UpiPaymentPanelProps) {
  const gpayUrl = buildGPayUrl({ amount, note });

  return (
    <div className="space-y-2.5 rounded-xl border border-blue-200 bg-blue-50/60 p-3 text-xs">
      <a
        href={gpayUrl}
        className="inline-flex h-10 w-full items-center justify-center gap-1.5 rounded-md bg-[#2563EB] px-3 text-xs font-semibold text-white shadow-sm transition-colors hover:bg-[#1D4ED8]"
      >
        <ExternalLink className="h-3.5 w-3.5" />
        Pay ₹{amount.toLocaleString("en-IN")} with Google Pay
      </a>

      <div className="space-y-1">
        <Label htmlFor="upi-utr-ref" className="text-[11px] text-[#334155]">
          Google Pay Transaction / UTR Reference{" "}
          <span className="font-normal text-[#64748B]">(optional, after paying)</span>
        </Label>
        <Input
          id="upi-utr-ref"
          value={utrRef}
          onChange={(e) => onUtrRefChange(e.target.value)}
          placeholder="e.g. 435912345678"
          className="h-9 bg-white text-base sm:h-8 sm:text-xs"
        />
      </div>
    </div>
  );
}
