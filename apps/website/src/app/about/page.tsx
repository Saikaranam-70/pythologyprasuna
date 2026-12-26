import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import {
  ArrowRight,
  Award,
  BookOpen,
  GraduationCap,
  ShieldCheck,
  Sparkles,
} from "lucide-react";
import { BRAND } from "@/lib/brand";
import { fetchBooks, fetchPublicCms } from "@/lib/api/catalog";
import { BookCard } from "@/components/catalog/book-card";
import { JssAppPromo } from "@/components/home/jss-app-promo";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { SectionHeading } from "@/components/ui/section-heading";
import { EmptyState } from "@/components/ui/empty-state";
import { Reveal } from "@/components/ui/reveal";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";

export const metadata: Metadata = {
  title: `About ${BRAND.doctor.name} — Professor of Pathology`,
  description: `${BRAND.doctor.name} (${BRAND.doctor.qualifications}), ${BRAND.doctor.designation} with ${BRAND.doctor.teachingExperience} — Founder & Author at ${BRAND.shortName} (${BRAND.domain}).`,
  keywords: [
    BRAND.doctor.name,
    "Dr. Siva Kumar Pathology",
    "MBBS MD Pathology",
    "Professor of Pathology",
    BRAND.shortName,
    BRAND.domain,
  ],
  alternates: { canonical: "/about" },
  openGraph: {
    type: "profile",
    title: `${BRAND.doctor.name} — ${BRAND.doctor.qualifications}`,
    description: `${BRAND.doctor.designation} (${BRAND.doctor.teachingExperience}) at ${BRAND.shortName}.`,
    url: `${BRAND.siteUrl}/about`,
    images: [
      {
        url: BRAND.doctor.portrait,
        width: 800,
        height: 960,
        alt: BRAND.doctor.portraitAlt,
      },
    ],
  },
};

export const revalidate = 15;

export default async function AboutPage() {
  const [cms, authorBooksRes, fallbackBooksRes] = await Promise.all([
    fetchPublicCms(),
    fetchBooks({ author: "dr-siva-kumar", size: 8 }),
    fetchBooks({ size: 8 }),
  ]);

  const publishedBooks =
    authorBooksRes.items.length > 0 ? authorBooksRes.items : fallbackBooksRes.items;

  const profileJsonLd = {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": "ProfilePage",
        url: `${BRAND.siteUrl}/about`,
        mainEntity: { "@id": `${BRAND.siteUrl}/#dr-siva-kumar` },
      },
      {
        "@type": "BreadcrumbList",
        itemListElement: [
          { "@type": "ListItem", position: 1, name: "Home", item: BRAND.siteUrl },
          { "@type": "ListItem", position: 2, name: `About ${BRAND.doctor.name}`, item: `${BRAND.siteUrl}/about` },
        ],
      },
    ],
  };

  return (
    <div>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(profileJsonLd) }}
      />
      {/* Academic Profile Navy & Gold Hero Band */}
      <section className="relative overflow-hidden border-b border-gold/30 bg-navy text-[#F5F0E7]">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -right-24 -top-24 h-96 w-96 rounded-full bg-gold/10 blur-3xl"
        />
        <div className="relative mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-16 lg:px-8 space-y-8">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: `About ${BRAND.doctor.name}` },
            ]}
            className="text-white/65 [&_a]:text-white/75 [&_a:hover]:text-gold-soft [&_span]:text-gold-soft"
          />

          <div className="grid items-center gap-10 lg:grid-cols-12">
            {/* Supplied Official Portrait */}
            <div className="lg:col-span-5 flex justify-center">
              <div className="relative w-full max-w-sm">
                <div className="relative aspect-[5/6] overflow-hidden rounded-2xl border-2 border-gold/55 bg-[#E8EEF5] shadow-2xl">
                  <Image
                    src={BRAND.doctor.portrait}
                    alt={BRAND.doctor.portraitAlt}
                    fill
                    sizes="(max-width: 1024px) 100vw, 400px"
                    className="object-cover object-top"
                    priority
                  />
                </div>
                <div className="mt-4 flex items-center justify-center gap-2 rounded-full border border-gold/40 bg-[#172844] px-4 py-1.5 text-xs font-medium text-gold-soft mx-auto w-fit">
                  <Sparkles className="h-3.5 w-3.5" />
                  <span>Founder &amp; Academic Author &bull; {BRAND.domain}</span>
                </div>
              </div>
            </div>

            {/* Verified Academic Dossier */}
            <div className="lg:col-span-7 space-y-5">
              <Badge variant="goldSolid">Verified Educator Profile</Badge>

              <div>
                <h1 className="font-serif text-3xl sm:text-5xl font-bold text-white tracking-tight">
                  {BRAND.doctor.name}
                </h1>
                <p className="mt-2 text-lg sm:text-xl font-semibold text-gold-soft">
                  {BRAND.doctor.qualifications}
                </p>
                <p className="mt-1 text-sm sm:text-base text-white/80">
                  {BRAND.doctor.designation} &bull; {BRAND.doctor.teachingExperience}
                </p>
              </div>

              <div className="h-px w-24 bg-gold/60" />

              <p className="font-reading text-base sm:text-lg leading-relaxed text-[#D7DFEC]">
                {BRAND.doctor.name} leads{" "}
                <strong className="text-white">{BRAND.shortName}</strong>, an educational digital publishing platform dedicated to structured medical and pathology learning resources read natively inside the{" "}
                <strong className="text-gold-soft">{BRAND.mobileAppName}</strong> app.
              </p>

              <div className="grid gap-4 sm:grid-cols-3 pt-2">
                <div className="rounded-xl border border-gold/35 bg-[#162640] p-4 space-y-1.5">
                  <GraduationCap className="h-5 w-5 text-gold-soft" />
                  <p className="text-[10px] font-bold uppercase tracking-widest text-white/60">
                    Qualifications
                  </p>
                  <p className="text-sm font-bold text-white">
                    {BRAND.doctor.qualifications}
                  </p>
                </div>
                <div className="rounded-xl border border-gold/35 bg-[#162640] p-4 space-y-1.5">
                  <Award className="h-5 w-5 text-crimson" />
                  <p className="text-[10px] font-bold uppercase tracking-widest text-white/60">
                    Designation
                  </p>
                  <p className="text-sm font-bold text-white">
                    {BRAND.doctor.designation}
                  </p>
                </div>
                <div className="rounded-xl border border-gold/35 bg-[#162640] p-4 space-y-1.5">
                  <BookOpen className="h-5 w-5 text-gold-soft" />
                  <p className="text-[10px] font-bold uppercase tracking-widest text-white/60">
                    Experience
                  </p>
                  <p className="text-sm font-bold text-white">
                    {BRAND.doctor.teachingExperience}
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-7xl px-4 py-14 sm:px-6 sm:py-16 lg:px-8 space-y-16">
        {/* Educational Philosophy & Publishing Vision */}
        <Reveal className="grid gap-8 lg:grid-cols-12 items-start">
          <div className="lg:col-span-8 space-y-5">
            <SectionHeading
              eyebrow="Academic Approach"
              title="Educational Philosophy & Publishing Mission"
              tone="crimson"
            />
            {cms.aboutPhilosophy ? (
              <Card className="p-6 sm:p-8 border-gold/30">
                <div className="font-reading text-lg leading-relaxed text-ink-secondary whitespace-pre-line">
                  {cms.aboutPhilosophy}
                </div>
              </Card>
            ) : (
              <Card className="p-6 sm:p-8 border-gold/30 space-y-4">
                <p className="font-reading text-base sm:text-lg leading-relaxed text-ink-secondary">
                  {BRAND.shortName} was founded by {BRAND.doctor.name} ({BRAND.doctor.qualifications}, {BRAND.doctor.designation}) to unify disciplined, structured academic publishing with distraction-free digital study in the {BRAND.mobileAppName} mobile reader.
                </p>
                <p className="text-xs text-ink-muted border-t border-line pt-3">
                  Additional biography notes, teaching philosophy statements, and verified updates are managed directly by the publisher in the Admin Panel.
                </p>
              </Card>
            )}
          </div>

          <Card className="lg:col-span-4 p-6 space-y-5 bg-subtle/70 border-gold/35">
            <div className="flex items-center gap-3.5">
              <div className="relative h-12 w-12 overflow-hidden rounded-full border border-gold/50 bg-white shadow-xs">
                <Image
                  src={BRAND.logo.compact}
                  alt={BRAND.logo.alt}
                  fill
                  sizes="48px"
                  className="object-contain p-0.5"
                />
              </div>
              <div>
                <p className="font-serif text-sm font-bold text-ink">{BRAND.shortName}</p>
                <p className="text-xs text-ink-muted">{BRAND.domain}</p>
              </div>
            </div>

            <div className="editorial-rule" />

            <div className="flex items-start gap-2.5 text-xs leading-relaxed text-ink-secondary">
              <ShieldCheck className="h-4 w-4 text-success shrink-0 mt-0.5" />
              <span>
                Every qualification and teaching credential shown here reflects verified academic identity without fabricated awards or claims.
              </span>
            </div>

            <div className="space-y-2.5">
              <Link href="/books" className="block">
                <Button variant="primary" size="sm" className="w-full">
                  Explore Published Books <ArrowRight className="h-3.5 w-3.5" />
                </Button>
              </Link>
              <Link href="/contact" className="block">
                <Button variant="outline" size="sm" className="w-full">
                  Contact Academic Office
                </Button>
              </Link>
            </div>
          </Card>
        </Reveal>

        {/* Published Bibliography */}
        <section className="space-y-8">
          <SectionHeading
            eyebrow="Academic Bibliography"
            title={`Publications by ${BRAND.doctor.name}`}
            ctaLabel="Explore Full Catalog"
            ctaHref="/books"
            tone="gold"
          />

          {publishedBooks.length > 0 ? (
            <Reveal className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {publishedBooks.map((book) => (
                <BookCard key={book.id} book={book} />
              ))}
            </Reveal>
          ) : (
            <EmptyState
              title="Forthcoming Titles"
              description={`Published books authored and curated by ${BRAND.doctor.name} will populate here upon catalog release.`}
              primaryAction={{ label: "Explore All Books", href: "/books" }}
            />
          )}
        </section>

        {/* Companion App Banner */}
        <Reveal>
          <JssAppPromo />
        </Reveal>
      </div>
    </div>
  );
}
