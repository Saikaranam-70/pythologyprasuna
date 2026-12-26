import Link from "next/link";
import Image from "next/image";
import {
  BookOpen,
  CheckCircle2,
  Download,
  Moon,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Sun,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { BRAND } from "@/lib/brand";

export function JssAppPromo() {
  return (
    <div className="relative overflow-hidden rounded-3xl border border-gold/45 bg-navy px-6 py-10 text-[#F5F0E7] shadow-card sm:px-10 sm:py-14 lg:grid lg:grid-cols-12 lg:items-center lg:gap-12">
      {/* Subtle background glow */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -right-20 -top-20 h-80 w-80 rounded-full bg-gold/10 blur-3xl"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -left-24 bottom-0 h-64 w-64 rounded-full bg-crimson/15 blur-3xl"
      />

      {/* Left Ecosystem Pitch */}
      <div className="relative z-10 lg:col-span-7 space-y-5">
        <div className="inline-flex items-center gap-2 rounded-full border border-gold/45 bg-white/8 px-3.5 py-1 text-[11px] font-bold uppercase tracking-[0.16em] text-gold-soft">
          <Sparkles className="h-3.5 w-3.5" />
          <span>Dedicated Mobile Reader</span>
        </div>

        <h2 className="font-serif text-3xl sm:text-4xl font-bold leading-tight text-white">
          Purchase on Website &amp; Read in{" "}
          <span className="text-gold-soft">{BRAND.mobileAppName}</span>
        </h2>

        <p className="max-w-xl text-sm sm:text-base leading-relaxed text-[#C9D2E0]">
          Purchase medical editions securely on{" "}
          <strong className="text-white">{BRAND.domain}</strong> with your email address, then install and sign in to the native{" "}
          <strong className="text-gold-soft">{BRAND.mobileAppName}</strong> Android reader app with that same email to unlock your library immediately.
        </p>

        <ul className="grid gap-3 sm:grid-cols-2 pt-1 text-xs sm:text-sm text-[#D6DEE9]">
          <li className="flex items-center gap-2.5">
            <CheckCircle2 className="h-4 w-4 text-gold-soft shrink-0" />
            <span>Native Android reader experience</span>
          </li>
          <li className="flex items-center gap-2.5">
            <CheckCircle2 className="h-4 w-4 text-gold-soft shrink-0" />
            <span>Light, Dark &amp; Sepia reading themes</span>
          </li>
          <li className="flex items-center gap-2.5">
            <CheckCircle2 className="h-4 w-4 text-gold-soft shrink-0" />
            <span>Instant email-to-library sync</span>
          </li>
          <li className="flex items-center gap-2.5">
            <CheckCircle2 className="h-4 w-4 text-gold-soft shrink-0" />
            <span>Protected single-device library access</span>
          </li>
        </ul>

        <div className="flex flex-wrap items-center gap-3 pt-2">
          <a
            href={BRAND.androidApp.downloadUrl}
            download={BRAND.androidApp.isPlayStoreLive ? undefined : BRAND.androidApp.fileName}
            target={BRAND.androidApp.isPlayStoreLive ? "_blank" : undefined}
            rel={BRAND.androidApp.isPlayStoreLive ? "noopener noreferrer" : undefined}
          >
            <Button variant="gold" size="md">
              <Download className="h-4 w-4" />
              {BRAND.androidApp.isPlayStoreLive
                ? `Download ${BRAND.mobileAppName} on Google Play`
                : `Download ${BRAND.mobileAppName} Android APK (${BRAND.androidApp.sizeLabel})`}
            </Button>
          </a>
          <Link href="/support">
            <Button variant="outlineDark" size="md">
              <Smartphone className="h-4 w-4" /> App Support
            </Button>
          </Link>
          <Link href="/faqs">
            <Button variant="outlineDark" size="md">
              Device Policy FAQs
            </Button>
          </Link>
        </div>

        {!BRAND.androidApp.isPlayStoreLive && (
          <p className="text-[11px] leading-relaxed text-[#A7B8D4]">
            Direct Android APK build for client &amp; reader access while the Google Play Store release is finalized. After downloading, open the APK file on Android and allow installs from your browser if prompted.
          </p>
        )}
      </div>

      {/* Right Crisp Mobile Reader Preview Mockup */}
      <div className="relative z-10 mt-10 lg:mt-0 lg:col-span-5 flex justify-center">
        <div className="w-full max-w-[18.5rem] rounded-[2rem] border-2 border-gold/50 bg-[#0B1526] p-3 shadow-2xl">
          <div className="rounded-[1.45rem] border border-white/10 bg-[#15243E] p-5 space-y-4">
            {/* App Top Bar inside Mockup */}
            <div className="flex items-center justify-between border-b border-white/10 pb-3">
              <div className="flex items-center gap-2.5">
                <div className="relative h-8 w-8 overflow-hidden rounded-full border border-gold/50 bg-white p-0.5">
                  <Image
                    src={BRAND.logo.compact}
                    alt={BRAND.logo.alt}
                    fill
                    sizes="32px"
                    className="object-contain"
                  />
                </div>
                <div>
                  <p className="font-serif text-sm font-bold text-white leading-none">
                    {BRAND.mobileAppName}
                  </p>
                  <p className="text-[10px] text-white/60 mt-0.5">My Library</p>
                </div>
              </div>
              <span className="inline-flex items-center gap-1 rounded-full border border-gold/40 bg-gold/10 px-2 py-0.5 text-[10px] font-semibold text-gold-soft">
                <ShieldCheck className="h-3 w-3" /> Verified
              </span>
            </div>

            {/* Active Book Card inside Mockup */}
            <div className="rounded-xl border border-gold/30 bg-[#101E34] p-3.5 space-y-2.5">
              <div className="flex items-center justify-between">
                <span className="text-[10px] font-semibold uppercase tracking-wider text-gold-soft">
                  Continue Reading
                </span>
                <BookOpen className="h-3.5 w-3.5 text-gold-soft" />
              </div>
              <p className="font-serif text-sm font-bold text-white leading-snug">
                Pathology Foundations &amp; Clinical Casebook
              </p>
              <p className="text-[11px] text-white/65">{BRAND.doctor.name}</p>
              <div className="space-y-1 pt-1">
                <div className="h-1.5 w-full overflow-hidden rounded-full bg-white/10">
                  <div className="h-full w-2/3 rounded-full bg-crimson" />
                </div>
                <p className="text-[10px] text-white/55">Saved reading progress</p>
              </div>
            </div>

            {/* Reader Modes Footer Strip */}
            <div className="flex items-center justify-between rounded-xl border border-white/10 bg-[#0F1B30] px-3 py-2 text-[10px] text-white/75">
              <span className="inline-flex items-center gap-1">
                <Sun className="h-3 w-3 text-gold-soft" /> Day
              </span>
              <span className="inline-flex items-center gap-1 text-[#E5C99A]">Sepia</span>
              <span className="inline-flex items-center gap-1">
                <Moon className="h-3 w-3 text-[#9BB6E6]" /> Night
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
