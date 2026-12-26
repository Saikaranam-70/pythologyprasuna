import type { Metadata } from "next";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { FaqAccordion, type FaqEntry } from "@/components/support/faq-accordion";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { Button } from "@/components/ui/button";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: "FAQs",
  description: `Frequently asked questions about exploring digital books on ${BRAND.domain} and reading in the ${BRAND.mobileAppName} mobile app.`,
  alternates: { canonical: "/faqs" },
};

const FAQS: FaqEntry[] = [
  {
    category: "Purchasing & Catalog",
    question: `How do I browse and purchase a book from ${BRAND.shortName}?`,
    answer: `Explore published books and synopses right here on ${BRAND.domain}. Add books to your cart or click Buy Now to complete secure Razorpay checkout with your email address, then log in to the ${BRAND.mobileAppName} Android app with that same email to unlock and read immediately.`,
  },
  {
    category: "JSS Mobile App",
    question: `How do I install and read my purchased books in the ${BRAND.mobileAppName} app?`,
    answer: `Download the native ${BRAND.mobileAppName} Android APK directly from the website (while Google Play Store release is pending), sign in using the same email address you used at checkout with OTP verification, and open My Library to read in Light, Dark, or Sepia mode with saved reading progress.`,
  },
  {
    category: "Device Security",
    question: `Why does ${BRAND.mobileAppName} allow only one active mobile device per account?`,
    answer: `To protect copyrighted educational editions authored by ${BRAND.doctor.name}, each account is bound to one active mobile device at a time. Reinstalling the app on the same account does not bypass device verification.`,
  },
  {
    category: "Device Transfer",
    question: "What happens if I lose my phone or upgrade to a new device?",
    answer: `Install ${BRAND.mobileAppName} on your new phone, verify your account OTP, and submit a Device Replacement Request with your reason. Once reviewed and approved by an administrator, your previous device session is revoked and your new phone activates cleanly with your library intact.`,
  },
  {
    category: "Refunds",
    question: "Are refunds available for digital books?",
    answer:
      "Please review our Refund & Cancellation Policy for eligible duplicate-charge or failed-transaction resolutions. When a refund is processed, the corresponding book entitlement is automatically revoked.",
  },
];

export default function FaqsPage() {
  const faqJsonLd = {
    "@context": "https://schema.org",
    "@type": "FAQPage",
    mainEntity: FAQS.map((item) => ({
      "@type": "Question",
      name: item.question,
      acceptedAnswer: {
        "@type": "Answer",
        text: item.answer,
      },
    })),
  };

  return (
    <div>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(faqJsonLd) }}
      />
      {/* Header Band */}
      <section className="border-b border-line bg-subtle/70">
        <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6 sm:py-12 lg:px-8 space-y-4">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: "FAQs" },
            ]}
          />
          <div className="space-y-2">
            <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
              Help Center
            </span>
            <h1 className="font-serif text-3xl sm:text-4xl font-bold text-ink tracking-tight">
              Frequently Asked Questions
            </h1>
            <p className="text-sm sm:text-base text-ink-muted">
              Clear guidance on catalog discovery, digital book access, and the {BRAND.mobileAppName} mobile reader.
            </p>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8 space-y-10">
        <FaqAccordion items={FAQS} />

        <div className="rounded-2xl border border-gold/40 bg-navy p-6 sm:p-8 text-white flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 shadow-card">
          <div className="space-y-1">
            <p className="font-serif text-xl font-bold text-white">Still need assistance?</p>
            <p className="text-sm text-[#C9D2E0]">
              Reach our academic support desk for billing references or {BRAND.mobileAppName} device verification help.
            </p>
          </div>
          <Link href="/contact" className="shrink-0">
            <Button variant="gold" size="md">
              Contact Support <ArrowRight className="h-4 w-4" />
            </Button>
          </Link>
        </div>
      </div>
    </div>
  );
}
