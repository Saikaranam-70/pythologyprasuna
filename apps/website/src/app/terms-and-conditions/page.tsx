import type { Metadata } from "next";
import { ShieldCheck } from "lucide-react";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { Card } from "@/components/ui/card";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: "Terms & Conditions",
  alternates: { canonical: "/terms-and-conditions" },
};

export default function TermsPage() {
  return (
    <div>
      <section className="border-b border-line bg-subtle/70">
        <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6 lg:px-8 space-y-4">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: "Terms & Conditions" },
            ]}
          />
          <div className="space-y-1.5">
            <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
              Policies &amp; Governance
            </span>
            <h1 className="font-serif text-3xl sm:text-4xl font-bold text-ink">
              Terms &amp; Conditions
            </h1>
            <p className="text-xs sm:text-sm text-ink-muted">
              Governing {BRAND.shortName} ({BRAND.domain}) and the {BRAND.mobileAppName} Mobile Reader
            </p>
          </div>
        </div>
      </section>

      <article className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
        <Card className="p-6 sm:p-10 space-y-8 border-gold/30">
          <div className="flex items-center gap-2.5 text-xs font-semibold text-royal border-b border-line pb-4">
            <ShieldCheck className="h-4 w-4 text-gold shrink-0" />
            <span>Academic Licensing &amp; Authorized Usage Terms</span>
          </div>

          <div className="space-y-7 font-reading text-base sm:text-lg leading-relaxed text-ink-secondary">
            <section className="space-y-2">
              <h2 className="font-serif text-xl font-bold text-ink">1. Digital License &amp; Permitted Use</h2>
              <p>
                All educational books and materials published by {BRAND.shortName} and {BRAND.doctor.name} are licensed strictly for personal, non-commercial educational study by the purchasing account holder. Redistribution, screen-capture sharing, or unauthorized copying is prohibited.
              </p>
            </section>
            <section className="space-y-2">
              <h2 className="font-serif text-xl font-bold text-ink">2. One Active Mobile Device Policy</h2>
              <p>
                Each customer account may bind one active mobile device at a time in the {BRAND.mobileAppName} application. Device transfers due to loss or hardware upgrade require a Device Replacement Request approved by an administrator.
              </p>
            </section>
            <section className="space-y-2">
              <h2 className="font-serif text-xl font-bold text-ink">3. Educational Disclaimer</h2>
              <p>
                Publications are designed for educational and academic reference and do not substitute individualized clinical judgment or patient-specific medical care.
              </p>
            </section>
          </div>
        </Card>
      </article>
    </div>
  );
}
