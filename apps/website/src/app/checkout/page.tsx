import React, { Suspense } from "react";
import { WebsiteCheckoutClient } from "@/components/checkout/website-checkout-client";

export default function CheckoutPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-4xl px-4 py-16 text-center text-sm text-ink-muted">
          Loading secure Razorpay checkout...
        </div>
      }
    >
      <WebsiteCheckoutClient />
    </Suspense>
  );
}
