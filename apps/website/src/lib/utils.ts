import { clsx, type ClassValue } from "clsx";
import { twMerge } from "tailwind-merge";

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatPriceMinor(amountMinor: number, currency = "INR"): string {
  const amount = amountMinor / 100;
  try {
    return new Intl.NumberFormat(currency === "INR" ? "en-IN" : "en-US", {
      style: "currency",
      currency,
      maximumFractionDigits: amountMinor % 100 === 0 ? 0 : 2,
    }).format(amount);
  } catch {
    return `${currency} ${amount.toFixed(2)}`;
  }
}

export function computeDiscountPercent(priceMinor: number, discountPriceMinor?: number | null): number {
  if (!discountPriceMinor || discountPriceMinor >= priceMinor || priceMinor <= 0) return 0;
  return Math.round(((priceMinor - discountPriceMinor) / priceMinor) * 100);
}
