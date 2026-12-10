import type { Metadata } from "next";
import { ShieldCheck } from "lucide-react";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { Card } from "@/components/ui/card";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: "Privacy Policy",
  alternates: { canonical: "/privacy-policy" },
};

export default function PrivacyPolicyPage() {
  return (
    <div>
      <section className="border-b border-line bg-subtle/70">
        <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6 lg:px-8 space-y-4">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: "Privacy Policy" },
            ]}
          />
          <div className="space-y-1.5">
            <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
              Policies &amp; Governance
            </span>
            <h1 className="font-serif text-3xl sm:text-4xl font-bold text-ink">
              Privacy Policy
            </h1>
            <p className="text-xs sm:text-sm text-ink-muted">
              Effective for {BRAND.shortName} ({BRAND.domain}) and the {BRAND.mobileAppName} Mobile Application
            </p>
          </div>
        </div>
      </section>

      <article className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
        <Card className="p-6 sm:p-10 space-y-8 border-gold/30">
          <div className="flex items-center gap-2.5 text-xs font-semibold text-royal border-b border-line pb-4">
            <ShieldCheck className="h-4 w-4 text-gold shrink-0" />
            <span>Reader Data &amp; Account Security Standards</span>
          </div>

          <div className="space-y-7 font-reading text-base sm:text-lg leading-relaxed text-ink-secondary">
            <section className="space-y-2">
              <h2 className="font-serif text-xl font-bold text-ink">1. Information We Collect</h2>
              <p>
                We collect reader registration details (full name, email address, optional phone number, country, and reading preferences), order &amp; billing records processed via Razorpay, reading progress/bookmarks/notes synced to your account, and secure installation identifiers required to enforce our single-active-device policy on {BRAND.mobileAppName}.
              </p>
            </section>
            <section className="space-y-2">
              <h2 className="font-serif text-xl font-bold text-ink">2. Payment Security</h2>
              <p>
                Card, UPI, and banking credentials are handled directly by Razorpay and are never stored on {BRAND.shortName} servers. We retain only transaction references, invoice records, and verification signatures required for accounting and entitlement delivery.
              </p>
            </section>
            <section className="space-y-2">
              <h2 className="font-serif text-xl font-bold text-ink">3. Contact</h2>
              <p>
                For privacy or data deletion requests, write to{" "}
                <strong className="text-ink font-sans text-sm">{BRAND.supportEmail}</strong>.
              </p>
            </section>
          </div>
        </Card>
      </article>
    </div>
  );
}
