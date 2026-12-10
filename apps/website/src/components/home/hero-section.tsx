"use client";

import React, { useEffect, useRef } from "react";
import Link from "next/link";
import Image from "next/image";
import gsap from "gsap";
import { motion, useReducedMotion } from "framer-motion";
import { ArrowRight, BookOpen, CalendarClock, ShieldCheck, Smartphone } from "lucide-react";
import { Button } from "@/components/ui/button";
import { BookCoverVisual } from "@/components/catalog/book-cover-visual";
import { BRAND } from "@/lib/brand";
import type { Book } from "@/lib/types/publishing";

interface HeroSectionProps {
  heading?: string;
  subheading?: string;
  featuredBooks?: Book[];
}

function EditorialHeroHeading({ heading }: { heading: string }) {
  const defaultTitle = "Explore Knowledge. Expand Understanding.";
  if (heading.trim() === defaultTitle) {
    return (
      <h1 className="font-serif text-3xl font-bold tracking-tight text-ink sm:text-5xl xl:text-[3.4rem] xl:leading-[1.08]">
        Explore <span className="text-crimson">Knowledge.</span>
        <br />
        Expand <span className="text-crimson">Understanding.</span>
      </h1>
    );
  }

  const words = heading.trim().split(/\s+/);
  if (words.length <= 2) {
    return (
      <h1 className="font-serif text-3xl font-bold tracking-tight text-ink sm:text-5xl xl:text-[3.4rem] xl:leading-[1.08]">
        {heading}
      </h1>
    );
  }
  const tail = words.pop();
  return (
    <h1 className="font-serif text-3xl font-bold tracking-tight text-ink sm:text-5xl xl:text-[3.4rem] xl:leading-[1.08]">
      {words.join(" ")} <span className="text-crimson">{tail}</span>
    </h1>
  );
}

export function HeroSection({
  heading = "Explore Knowledge. Expand Understanding.",
  subheading = "Discover educational books and learning resources from Knowledge of Quantum Medicine.",
  featuredBooks = [],
}: HeroSectionProps) {
  const bookStageRef = useRef<HTMLDivElement>(null);
  const prefersReducedMotion = useReducedMotion();

  // Strictly display real DB books from backend (no hardcoded fake book titles)
  const primaryBook = featuredBooks[0] ?? null;
  const secondaryBook = featuredBooks[1] ?? null;

  useEffect(() => {
    if (prefersReducedMotion || !bookStageRef.current) return;

    const ctx = gsap.context(() => {
      gsap.fromTo(
        ".hero-book-volume",
        { y: 14, opacity: 0 },
        {
          y: 0,
          opacity: 1,
          duration: 0.75,
          ease: "power3.out",
          stagger: 0.12,
        }
      );

      gsap.to(".hero-book-primary", {
        y: -6,
        duration: 3.6,
        repeat: -1,
        yoyo: true,
        ease: "sine.inOut",
      });
    }, bookStageRef);

    return () => ctx.revert();
  }, [prefersReducedMotion]);

  return (
    <section className="relative overflow-x-clip border-b border-line bg-gradient-to-br from-canvas via-canvas to-subtle">
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -left-24 top-8 h-[24rem] w-[38rem] rounded-[3.5rem] border border-gold/20 opacity-65"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -right-24 -top-20 h-[28rem] w-[28rem] rounded-full bg-gold/10 blur-3xl"
      />

      <div className="relative mx-auto grid max-w-7xl items-center gap-8 px-4 py-9 sm:px-6 sm:py-12 lg:grid-cols-12 lg:gap-8 lg:px-8 lg:py-14">
        {/* Left Editorial Column */}
        <motion.div
          initial={prefersReducedMotion ? false : { opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5 }}
          className="lg:col-span-6 space-y-5"
        >
          <div className="inline-flex items-center gap-2 rounded-full border border-gold/35 bg-surface px-3.5 py-1 shadow-xs">
            <span className="relative h-5 w-5 overflow-hidden rounded-full bg-white">
              <Image
                src={BRAND.logo.compact}
                alt={BRAND.logo.alt}
                fill
                sizes="20px"
                className="object-contain"
              />
            </span>
            <span className="text-[11px] font-bold uppercase tracking-[0.15em] text-ink-secondary">
              {BRAND.name}
            </span>
          </div>

          <EditorialHeroHeading heading={heading} />

          <p className="max-w-xl font-reading text-base leading-relaxed text-ink-secondary sm:text-lg">
            {subheading} Guided by{" "}
            <strong className="font-semibold text-crimson">{BRAND.doctor.name}</strong>,{" "}
            {BRAND.doctor.qualifications} &ndash; {BRAND.doctor.designation} with{" "}
            {BRAND.doctor.teachingExperience}.
          </p>

          <div className="flex flex-wrap items-center gap-3 pt-1">
            <Link href="/books">
              <Button variant="primary" size="lg" className="px-6">
                Explore Books <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>
            <Link href="/about">
              <Button variant="outline" size="lg" className="px-5">
                Discover More <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>
          </div>

          {/* Compact Ecosystem Trust Strip */}
          <div className="grid gap-3 pt-5 sm:grid-cols-3 border-t border-line/90">
            <div className="flex items-start gap-2.5">
              <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-gold/35 bg-surface text-crimson">
                <BookOpen className="h-4 w-4" />
              </span>
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-ink">
                  Digital Editions
                </p>
                <p className="text-xs leading-snug text-ink-muted">
                  Curated academic books
                </p>
              </div>
            </div>

            <div className="flex items-start gap-2.5">
              <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-gold/35 bg-surface text-crimson">
                <Smartphone className="h-4 w-4" />
              </span>
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-ink">
                  {BRAND.mobileAppName} Mobile Reader
                </p>
                <p className="text-xs leading-snug text-ink-muted">
                  Native Android &amp; iOS study
                </p>
              </div>
            </div>

            <div className="flex items-start gap-2.5">
              <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-gold/35 bg-surface text-crimson">
                <ShieldCheck className="h-4 w-4" />
              </span>
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-ink">
                  Exclusive to {BRAND.mobileAppName}
                </p>
                <p className="text-xs leading-snug text-ink-muted">
                  Purchase &amp; read in-app
                </p>
              </div>
            </div>
          </div>
        </motion.div>

        {/* Right Pedestal & Real Database Book Showcase + Dr. Siva Kumar Credential Badge */}
        <div
          ref={bookStageRef}
          className="lg:col-span-6 relative flex flex-col items-center justify-center pt-2 pb-6"
        >
          <div className="relative w-full max-w-[31rem] flex flex-col items-center">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute top-4 h-64 w-64 rounded-full bg-gold/15 blur-3xl"
            />
            <svg
              aria-hidden="true"
              viewBox="0 0 120 180"
              className="pointer-events-none hidden sm:block absolute left-4 bottom-20 h-32 w-20 text-gold/40"
              fill="currentColor"
            >
              <path d="M58 175 C56 125, 42 78, 12 20 C24 38, 36 52, 48 64 C32 62, 18 68, 6 78 C22 80, 38 86, 52 98 C34 98, 18 106, 8 118 C24 118, 40 124, 54 138 C56 150, 56 164, 58 175 Z" />
            </svg>
            <svg
              aria-hidden="true"
              viewBox="0 0 120 180"
              className="pointer-events-none hidden sm:block absolute right-4 bottom-24 h-32 w-20 text-gold/40 scale-x-[-1]"
              fill="currentColor"
            >
              <path d="M58 175 C56 125, 42 78, 12 20 C24 38, 36 52, 48 64 C32 62, 18 68, 6 78 C22 80, 38 86, 52 98 C34 98, 18 106, 8 118 C24 118, 40 124, 54 138 C56 150, 56 164, 58 175 Z" />
            </svg>

            {primaryBook ? (
              <div className="relative z-10 flex items-end justify-center gap-2 sm:gap-5 px-2 sm:px-4 pt-2 max-w-full">
                <Link
                  href={`/books/${encodeURIComponent(primaryBook.slug)}`}
                  className="hero-book-volume hero-book-primary block w-36 sm:w-48 transition-transform duration-300 hover:-translate-y-1.5"
                  style={{ transform: "perspective(900px) rotateY(8deg)" }}
                >
                  <BookCoverVisual
                    title={primaryBook.title}
                    author={primaryBook.authors.map((a) => a.name).join(", ") || BRAND.doctor.name}
                    format={primaryBook.format || "BOOK"}
                    coverUrl={primaryBook.coverUrl}
                    badgeLabel="JSS EDITION"
                    size="hero"
                    priority
                    className="w-full"
                  />
                </Link>

                {secondaryBook && (
                  <Link
                    href={`/books/${encodeURIComponent(secondaryBook.slug)}`}
                    className="hero-book-volume block w-32 sm:w-42 -ml-2 sm:-ml-4 mb-1 sm:mb-2 transition-transform duration-300 hover:-translate-y-1.5"
                    style={{ transform: "perspective(900px) rotateY(-10deg)" }}
                  >
                    <BookCoverVisual
                      title={secondaryBook.title}
                      author={secondaryBook.authors.map((a) => a.name).join(", ") || BRAND.doctor.name}
                      format={secondaryBook.format || "BOOK"}
                      coverUrl={secondaryBook.coverUrl}
                      badgeLabel={secondaryBook.isBestseller ? "Bestseller" : "Edition"}
                      size="md"
                      className="w-full"
                    />
                  </Link>
                )}
              </div>
            ) : (
              /* When catalog DB has 0 books yet, display Official Brand Imprint Crest (no fake book titles) */
              <div className="hero-book-volume hero-book-primary relative z-10 flex h-72 w-56 flex-col items-center justify-between rounded-r-xl rounded-l-[4px] border border-gold/55 bg-navy p-6 text-center text-white shadow-book">
                <span className="text-[10px] font-semibold uppercase tracking-[0.18em] text-gold-soft">
                  Official Imprint
                </span>
                <div className="relative h-24 w-24 overflow-hidden rounded-full border-2 border-gold/60 bg-white p-1">
                  <Image
                    src={BRAND.logo.primary}
                    alt={BRAND.logo.alt}
                    fill
                    sizes="96px"
                    className="object-contain"
                  />
                </div>
                <div>
                  <p className="font-serif text-sm font-bold text-white">
                    {BRAND.name}
                  </p>
                  <p className="text-[11px] text-gold-soft mt-1">{BRAND.domain}</p>
                </div>
              </div>
            )}

            {/* Marble Ivory Plinth Pedestal */}
            <div
              aria-hidden="true"
              className="relative z-0 -mt-2 h-6 sm:h-7 w-[88%] max-w-[25rem] rounded-[100%] border border-gold/30 bg-gradient-to-b from-white via-[#EDE6D8] to-[#D4CBB8] shadow-[0_16px_32px_-10px_rgba(16,30,52,0.25)]"
            />

            {/* Floating Navy Dr. Siva Kumar Credential Card */}
            <Link
              href="/about"
              className="group relative z-20 mt-6 sm:-mt-3 mx-auto sm:mx-0 sm:self-end sm:mr-2 w-full max-w-[22.5rem] rounded-2xl border border-gold/45 bg-navy px-4 sm:px-5 py-3.5 pr-24 sm:pr-28 text-white shadow-[0_16px_36px_-10px_rgba(16,30,52,0.45)] transition-transform duration-200 hover:-translate-y-0.5"
            >
              <div className="space-y-0.5">
                <p className="font-serif text-base sm:text-lg font-bold text-white leading-tight group-hover:text-gold-soft transition-colors">
                  {BRAND.doctor.name}
                </p>
                <p className="text-xs font-semibold text-gold-soft">
                  {BRAND.doctor.qualifications}
                </p>
                <p className="text-xs text-white/80">
                  {BRAND.doctor.designation}
                </p>
                <div className="pt-1">
                  <span className="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-white/8 px-2.5 py-0.5 text-[10.5px] sm:text-[11px] font-medium text-white/90">
                    <CalendarClock className="h-3 w-3 text-gold-soft shrink-0" />
                    {BRAND.doctor.teachingExperience}
                  </span>
                </div>
              </div>

              <div className="absolute -top-5 sm:-top-6 right-3 sm:right-4 h-20 w-20 sm:h-24 sm:w-24 overflow-hidden rounded-full border-[3px] border-gold-soft bg-[#E8EEF5] ring-4 ring-navy shadow-xl">
                <Image
                  src={BRAND.doctor.portrait}
                  alt={BRAND.doctor.portraitAlt}
                  fill
                  sizes="96px"
                  className="object-cover object-top"
                  priority
                />
              </div>
            </Link>
          </div>
        </div>
      </div>
    </section>
  );
}
