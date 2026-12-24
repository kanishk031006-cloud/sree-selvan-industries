const UPI_PAYEE_ID = "vikaash1805-1@okaxis";
const UPI_PAYEE_NAME = "Sree Selvan Industries";
const GPAY_ANDROID_PACKAGE = "com.google.android.apps.nbu.paisa.user";

export interface UpiPaymentParams {
  amount: number;
  note?: string;
  transactionRef?: string;
}

function buildUpiQueryString({ amount, note, transactionRef }: UpiPaymentParams): string {
  const safeAmount = Math.max(1, Number(amount) || 0).toFixed(2);
  const cleanNote =
    (note ?? "Sree Selvan Industries Order")
      .replace(/[^a-zA-Z0-9 .,-]/g, "")
      .trim()
      .slice(0, 50) || "Sree Selvan Industries Order";

  const pairs = [
    `pa=${UPI_PAYEE_ID}`,
    `pn=${encodeURIComponent(UPI_PAYEE_NAME)}`,
    `am=${safeAmount}`,
    `cu=INR`,
    `tn=${encodeURIComponent(cleanNote)}`,
  ];

  if (transactionRef) {
    const cleanRef = transactionRef.replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 35);
    if (cleanRef) {
      pairs.push(`tr=${encodeURIComponent(cleanRef)}`);
    }
  }

  return pairs.join("&");
}

function isAndroidDevice(): boolean {
  if (typeof navigator === "undefined") {
    return false;
  }
  return /Android/i.test(navigator.userAgent);
}

/**
 * Builds a Google Pay-only payment URI targeting the configured receiver UPI ID.
 * Uses an explicit Android package intent on Android so only Google Pay handles it,
 * and Google Pay's `tez://` scheme on iOS and other platforms.
 */
export function buildGPayUrl(params: UpiPaymentParams): string {
  const query = buildUpiQueryString(params);
  if (isAndroidDevice()) {
    return `intent://pay?${query}#Intent;scheme=upi;package=${GPAY_ANDROID_PACKAGE};end;`;
  }
  return `tez://upi/pay?${query}`;
}

export function launchGPay(params: UpiPaymentParams): string {
  const url = buildGPayUrl(params);
  if (typeof window !== "undefined") {
    window.location.href = url;
  }
  return url;
}
