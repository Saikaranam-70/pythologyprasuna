import type { Metadata } from "next";
import Link from "next/link";
import {
  ArrowRight,
  CreditCard,
  Download,
  Mail,
  RefreshCw,
  ShieldAlert,
  Smartphone,
} from "lucide-react";
import { JssAppPromo } from "@/components/home/jss-app-promo";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: "Support",
  description: `Reader, billing, and ${BRAND.mobileAppName} mobile app support for ${BRAND.shortName}.`,
  alternates: { canonical: "/support" },
};

export default function SupportPage() {
  return (
    <div>
      {/* Header Band */}
      <section className="border-b border-line bg-subtle/70">
        <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 sm:py-12 lg:px-8 space-y-4">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: "Support Center" },
            ]}
          />
          <div className="space-y-2">
            <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
              Reader Support Center
            </span>
            <h1 className="font-serif text-3xl sm:text-4xl lg:text-[2.6rem] font-bold text-ink tracking-tight">
              {BRAND.mobileAppName} App &amp; Publishing Support
            </h1>
            <p className="max-w-2xl text-sm sm:text-base text-ink-muted">
              Guidance for OTP sign-in, single-device binding, replacement requests, and verified purchase support.
            </p>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8 space-y-12">
        <div className="grid gap-6 md:grid-cols-2">
          <Card className="p-7 space-y-3 border-line hover:border-gold/55 transition-colors">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl border border-crimson/25 bg-crimson/10 text-crimson">
              <Smartphone className="h-5 w-5" />
            </div>
            <h2 className="font-serif text-xl font-bold text-ink">
              Installing &amp; Signing Into {BRAND.mobileAppName}
            </h2>
            <p className="text-sm leading-relaxed text-ink-secondary">
              Download the native {BRAND.mobileAppName} application for Android and verify with your purchase email OTP to unlock your library and sync reading progress.
            </p>
            <div className="pt-1">
              <a
                href={BRAND.androidApp.downloadUrl}
                download={BRAND.androidApp.isPlayStoreLive ? undefined : BRAND.androidApp.fileName}
                target={BRAND.androidApp.isPlayStoreLive ? "_blank" : undefined}
                rel={BRAND.androidApp.isPlayStoreLive ? "noopener noreferrer" : undefined}
              >
                <Button variant="gold" size="sm">
                  <Download className="h-4 w-4" />
                  {BRAND.androidApp.isPlayStoreLive
                    ? `Get ${BRAND.mobileAppName} on Google Play`
                    : `Download ${BRAND.mobileAppName} APK (${BRAND.androidApp.sizeLabel})`}
                </Button>
              </a>
            </div>
          </Card>

          <Card className="p-7 space-y-3 border-line hover:border-gold/55 transition-colors">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl border border-royal/25 bg-royal/10 text-royal">
              <RefreshCw className="h-5 w-5" />
            </div>
            <h2 className="font-serif text-xl font-bold text-ink">
              Lost or Upgraded Device Replacement
            </h2>
            <p className="text-sm leading-relaxed text-ink-secondary">
              If a &ldquo;One Active Device Policy&rdquo; notice appears when signing into a new phone, submit a Device Replacement Request directly inside {BRAND.mobileAppName} for administrator review and activation.
            </p>
          </Card>

          <Card className="p-7 space-y-3 border-line hover:border-gold/55 transition-colors">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl border border-gold/35 bg-gold/15 text-gold">
              <CreditCard className="h-5 w-5" />
            </div>
            <h2 className="font-serif text-xl font-bold text-ink">
              Payment &amp; Order Reference Help
            </h2>
            <p className="text-sm leading-relaxed text-ink-secondary">
              If an in-app payment debit needs verification, keep your order number or payment reference ID handy so our support team can confirm your entitlement promptly.
            </p>
          </Card>

          <Card className="p-7 space-y-3 border-line hover:border-gold/55 transition-colors">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl border border-crimson/25 bg-crimson/10 text-crimson">
              <ShieldAlert className="h-5 w-5" />
            </div>
            <h2 className="font-serif text-xl font-bold text-ink">
              Account Security &amp; Suspicious Activity
            </h2>
            <p className="text-sm leading-relaxed text-ink-secondary">
              Notice an unexpected OTP or unrecognized device request? Write immediately to{" "}
              <strong className="text-ink">{BRAND.supportEmail}</strong> so active refresh sessions can be revoked.
            </p>
          </Card>
        </div>

        <div className="flex flex-wrap gap-3">
          <Link href="/contact">
            <Button variant="primary" size="md">
              <Mail className="h-4 w-4" /> Submit a Support Inquiry
            </Button>
          </Link>
          <Link href="/faqs">
            <Button variant="outline" size="md">
              Browse FAQs <ArrowRight className="h-4 w-4" />
            </Button>
          </Link>
        </div>

        <JssAppPromo />
      </div>
    </div>
  );
}
