import type { Metadata } from "next";
import { ShieldCheck } from "lucide-react";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { Card } from "@/components/ui/card";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: "Refund Policy",
  alternates: { canonical: "/refund-policy" },
};

export default function RefundPolicyPage() {
  return (
    <div>
      <section className="border-b border-line bg-subtle/70">
        <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6 lg:px-8 space-y-4">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: "Refund & Cancellation Policy" },
            ]}
          />
          <div className="space-y-1.5">
            <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
              Policies &amp; Governance
            </span>
            <h1 className="font-serif text-3xl sm:text-4xl font-bold text-ink">
              Refund &amp; Cancellation Policy
            </h1>
            <p className="text-xs sm:text-sm text-ink-muted">
              Applicable to digital purchases associated with {BRAND.shortName} and {BRAND.mobileAppName}
            </p>
          </div>
        </div>
      </section>

      <article className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
        <Card className="p-6 sm:p-10 space-y-8 border-gold/30">
          <div className="flex items-center gap-2.5 text-xs font-semibold text-royal border-b border-line pb-4">
            <ShieldCheck className="h-4 w-4 text-gold shrink-0" />
            <span>Digital Entitlement &amp; Billing Resolution Policy</span>
          </div>

          <div className="space-y-7 font-reading text-base sm:text-lg leading-relaxed text-ink-secondary">
            <section className="space-y-2">
              <h2 className="font-serif text-xl font-bold text-ink">1. Digital Content Entitlements</h2>
              <p>
                Because digital educational editions unlock immediately in your {BRAND.mobileAppName} library after payment verification, completed digital purchases are generally non-refundable once accessed.
              </p>
            </section>
            <section className="space-y-2">
              <h2 className="font-serif text-xl font-bold text-ink">2. Duplicate Charges &amp; Technical Failures</h2>
              <p>
                If a duplicate payment occurs or a charge was captured without entitlement activation, contact{" "}
                <strong className="text-ink font-sans text-sm">{BRAND.supportEmail}</strong> with your order number and payment reference within 7 days. Approved refunds are issued back to the original payment method and automatically revoke the refunded book entitlement.
              </p>
            </section>
          </div>
        </Card>
      </article>
    </div>
  );
}
