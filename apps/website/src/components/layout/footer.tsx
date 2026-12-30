import Link from "next/link";
import { Mail, Smartphone, ShieldCheck, BookOpen } from "lucide-react";
import { BrandLogo } from "./brand-logo";
import { BRAND } from "@/lib/brand";

export function Footer() {
  return (
    <footer className="border-t border-line bg-subtle text-ink-secondary">
      <div className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="grid gap-10 md:grid-cols-2 lg:grid-cols-4">
          {/* Column 1: Brand Identity */}
          <div className="space-y-4">
            <BrandLogo variant="horizontal" showSubtitle={false} />
            <p className="text-sm leading-relaxed text-ink-secondary">
              Educational digital publishing platform led by{" "}
              <strong className="text-ink">{BRAND.doctor.name}</strong> (
              {BRAND.doctor.qualifications}, {BRAND.doctor.designation},{" "}
              {BRAND.doctor.teachingExperience}).
            </p>
            <div className="inline-flex items-center gap-2 rounded-full border border-gold/45 bg-surface px-3.5 py-1.5 text-xs font-medium text-ink shadow-xs">
              <Smartphone className="h-3.5 w-3.5 text-crimson" />
              <span>Companion Mobile Reader:</span>
              <strong className="text-crimson">{BRAND.mobileAppName}</strong>
            </div>
          </div>

          {/* Column 2: Publishing Catalog */}
          <div>
            <h3 className="font-serif text-sm font-bold uppercase tracking-wider text-ink">
              Publishing Catalog
            </h3>
            <div className="mt-2 mb-4 h-0.5 w-8 bg-gold/60 rounded-full" />
            <ul className="space-y-2.5 text-sm">
              <li>
                <Link href="/books" className="hover:text-crimson transition-colors">
                  Explore All Books
                </Link>
              </li>
              <li>
                <Link href="/categories" className="hover:text-crimson transition-colors">
                  Categories
                </Link>
              </li>
              <li>
                <Link href="/bestsellers" className="hover:text-crimson transition-colors">
                  Bestsellers
                </Link>
              </li>
              <li>
                <Link href="/new-releases" className="hover:text-crimson transition-colors">
                  New Releases
                </Link>
              </li>
              <li>
                <Link href="/about" className="hover:text-crimson transition-colors">
                  About {BRAND.doctor.name}
                </Link>
              </li>
            </ul>
          </div>

          {/* Column 3: Reader & App Support */}
          <div>
            <h3 className="font-serif text-sm font-bold uppercase tracking-wider text-ink">
              Reader &amp; App Support
            </h3>
            <div className="mt-2 mb-4 h-0.5 w-8 bg-gold/60 rounded-full" />
            <ul className="space-y-2.5 text-sm">
              <li>
                <a
                  href={BRAND.androidApp.downloadUrl}
                  download={BRAND.androidApp.isPlayStoreLive ? undefined : BRAND.androidApp.fileName}
                  target={BRAND.androidApp.isPlayStoreLive ? "_blank" : undefined}
                  rel={BRAND.androidApp.isPlayStoreLive ? "noopener noreferrer" : undefined}
                  className="hover:text-crimson transition-colors font-medium text-ink"
                >
                  {BRAND.androidApp.isPlayStoreLive
                    ? `Get the ${BRAND.mobileAppName} Mobile App`
                    : `Download ${BRAND.mobileAppName} App (Android)`}
                </a>
              </li>
              <li>
                <Link href="/faqs" className="hover:text-crimson transition-colors">
                  FAQs
                </Link>
              </li>
              <li>
                <Link href="/support" className="hover:text-crimson transition-colors">
                  Device Support
                </Link>
              </li>
              <li>
                <Link href="/contact" className="hover:text-crimson transition-colors">
                  Contact Publisher
                </Link>
              </li>
              <li className="flex items-center gap-2 pt-1.5 text-xs text-ink-muted">
                <Mail className="h-3.5 w-3.5 text-crimson shrink-0" />
                <span>{BRAND.supportEmail}</span>
              </li>
            </ul>
          </div>

          {/* Column 4: Policies & Legal */}
          <div>
            <h3 className="font-serif text-sm font-bold uppercase tracking-wider text-ink">
              Policies &amp; Legal
            </h3>
            <div className="mt-2 mb-4 h-0.5 w-8 bg-gold/60 rounded-full" />
            <ul className="space-y-2.5 text-sm">
              <li><Link href="/delete-account" className="hover:text-crimson transition-colors">Delete JSS account</Link></li>
              <li>
                <Link href="/privacy-policy" className="hover:text-crimson transition-colors">
                  Privacy Policy
                </Link>
              </li>
              <li>
                <Link href="/terms-and-conditions" className="hover:text-crimson transition-colors">
                  Terms &amp; Conditions
                </Link>
              </li>
              <li>
                <Link href="/refund-policy" className="hover:text-crimson transition-colors">
                  Refund &amp; Cancellation Policy
                </Link>
              </li>
            </ul>
            <div className="mt-5 rounded-xl border border-gold/30 bg-surface p-3.5 text-xs text-ink-muted space-y-1.5 shadow-xs">
              <div className="flex items-center gap-1.5 font-semibold text-ink">
                <ShieldCheck className="h-4 w-4 text-gold" />
                <span>Protected Digital Editions</span>
              </div>
              <p className="leading-relaxed">
                Purchases, personal libraries, and encrypted digital study editions are accessed inside the {BRAND.mobileAppName} mobile application.
              </p>
            </div>
          </div>
        </div>

        <div className="editorial-rule my-9" />

        <div className="flex flex-col items-center justify-between gap-4 text-xs text-ink-muted sm:flex-row">
          <p>
            &copy; {new Date().getFullYear()} {BRAND.shortName} ({BRAND.domain}). All rights reserved.
          </p>
          <p className="flex items-center gap-1.5">
            <BookOpen className="h-3.5 w-3.5 text-gold" />
            <span>Official Digital Publishing Platform &bull; {BRAND.domain}</span>
          </p>
        </div>
      </div>
    </footer>
  );
}
