"use client";

import React from "react";
import Link from "next/link";
import { motion, useReducedMotion } from "framer-motion";
import { ArrowRight, Atom, BookOpen, Play } from "lucide-react";
import { HeroVisuals } from "./hero-visuals";
import { BookShowcase } from "./book-showcase";
import { DoctorProfileCard } from "./doctor-profile-card";
import { FeatureHighlights } from "./feature-highlights";
import { BRAND } from "@/lib/brand";
import type { Book } from "@/lib/types/publishing";

interface HeroSectionProps {
  heading?: string;
  subheading?: string;
  featuredBooks?: Book[];
}

function HeroEditorialHeadline({ heading }: { heading: string }) {
  const defaultTitle = "Explore Knowledge. Expand Understanding.";
  if (heading.trim() === defaultTitle) {
    return (
      <h1 className="font-serif text-[2.25rem] sm:text-[3rem] lg:text-[3.2rem] xl:text-[3.75rem] font-bold leading-[1.06] tracking-[-0.015em] text-white">
        Explore{" "}
        <span className="bg-gradient-to-b from-[#FFE388] via-[#F5C542] to-[#D99B1C] bg-clip-text text-transparent">
          Knowledge.
        </span>
        <br />
        Expand{" "}
        <span className="bg-gradient-to-b from-[#FFE388] via-[#F5C542] to-[#D99B1C] bg-clip-text text-transparent">
          Understanding.
        </span>
      </h1>
    );
  }

  const words = heading.trim().split(/\s+/);
  const lastWord = words.length > 1 ? words.pop() : "";
  return (
    <h1 className="font-serif text-[2.25rem] sm:text-[3rem] lg:text-[3.2rem] xl:text-[3.75rem] font-bold leading-[1.06] tracking-[-0.015em] text-white">
      {words.join(" ")}{" "}
      {lastWord && (
        <span className="bg-gradient-to-b from-[#FFE388] via-[#F5C542] to-[#D99B1C] bg-clip-text text-transparent">
          {lastWord}
        </span>
      )}
    </h1>
  );
}

export function HeroSection({
  heading = "Explore Knowledge. Expand Understanding.",
  subheading = "Discover educational books and learning resources from Knowledge of Quantum Medicine.",
  featuredBooks = [],
}: HeroSectionProps) {
  const prefersReducedMotion = useReducedMotion();

  const primaryBook = featuredBooks[0] ?? null;
  const secondaryBook = featuredBooks[1] ?? null;

  return (
    <section className="relative overflow-hidden bg-[#040B24] text-white">
      <HeroVisuals />

      <div className="relative z-10 mx-auto max-w-[1380px] px-4 sm:px-6 lg:pl-[116px] xl:pl-[158px] 2xl:pl-[164px] lg:pr-8 pt-7 sm:pt-10 lg:pt-11 pb-20 sm:pb-24 lg:pb-28">
        <div className="grid grid-cols-1 lg:grid-cols-12 items-center gap-9 lg:gap-6">
          {/* Left Content Column */}
          <motion.div
            initial={prefersReducedMotion ? false : { opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45 }}
            className="lg:col-span-6 space-y-5 relative z-20"
          >
            {/* Brand Pill Badge */}
            <div className="inline-flex items-center gap-2 rounded-full border border-blue-300/25 bg-[#091842]/80 px-3.5 py-1.5 backdrop-blur-md shadow-[0_0_20px_rgba(37,99,235,0.2)]">
              <Atom className="h-4 w-4 shrink-0 text-[#F5C542]" aria-hidden="true" />
              <span className="text-[10.5px] sm:text-[11px] font-semibold uppercase tracking-[0.13em] text-white/95">
                {BRAND.name}
              </span>
            </div>

            {/* Serif Title + Signature Glowing Pink/Red Beam Underline */}
            <div className="space-y-3">
              <HeroEditorialHeadline heading={heading} />
              <div
                aria-hidden="true"
                className="h-[3px] w-64 sm:w-[23.5rem] max-w-full rounded-full bg-gradient-to-r from-[#FF275C] via-[#F43F8E] to-transparent shadow-[0_0_16px_rgba(255,39,92,0.9)]"
              />
            </div>

            {/* Supporting Bio Description */}
            <p className="max-w-[33rem] text-sm sm:text-[15.5px] leading-relaxed text-[#D4E0FA]">
              {subheading} Guided by{" "}
              <strong className="font-semibold text-[#F6C84C]">
                {BRAND.doctor.name}
              </strong>
              , {BRAND.doctor.qualifications} &ndash;{" "}
              {BRAND.doctor.designation} with {BRAND.doctor.teachingExperience}.
            </p>

            {/* Primary & Secondary CTAs */}
            <div className="flex flex-wrap items-center gap-3.5 pt-1">
              <Link
                href="/books"
                className="inline-flex h-11 sm:h-12 items-center gap-2 rounded-full border border-pink-300/40 bg-gradient-to-r from-[#FF2A5F] via-[#E81D5A] to-[#C8114A] px-6 sm:px-7 text-sm font-semibold text-white shadow-[0_8px_28px_rgba(244,36,87,0.58)] transition-all duration-200 hover:-translate-y-0.5 hover:shadow-[0_10px_34px_rgba(244,36,87,0.82)] hover:brightness-105"
              >
                <BookOpen className="h-4 w-4 shrink-0" />
                <span>Explore Books</span>
                <ArrowRight className="h-4 w-4 shrink-0" />
              </Link>

              <Link
                href="/about"
                className="inline-flex h-11 sm:h-12 items-center gap-2 rounded-full border border-blue-200/35 bg-[#0A1840]/75 px-6 text-sm font-semibold text-white backdrop-blur-md transition-all duration-200 hover:-translate-y-0.5 hover:border-cyan-300/65 hover:bg-[#102359]/85"
              >
                <Play className="h-3.5 w-3.5 fill-white text-white shrink-0" />
                <span>Discover More</span>
              </Link>
            </div>
          </motion.div>

          {/* Right Book Showcase + Golden Podium + Floating Doctor Card */}
          <motion.div
            initial={prefersReducedMotion ? false : { opacity: 0, y: 14 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.55, delay: 0.08 }}
            className="lg:col-span-6 relative z-20 flex flex-col items-center pb-2 sm:pb-8 lg:pb-6"
          >
            <BookShowcase
              primaryBookHref={
                primaryBook ? `/books/${encodeURIComponent(primaryBook.slug)}` : "/books"
              }
              secondaryBookHref={
                secondaryBook
                  ? `/books/${encodeURIComponent(secondaryBook.slug)}`
                  : "/books"
              }
            />

            <DoctorProfileCard className="w-full max-w-[340px] mt-4 sm:mt-0 sm:absolute sm:-bottom-2 sm:right-2 xl:right-0 z-30" />
          </motion.div>
        </div>

        {/* Four Compact Feature Highlights */}
        <div className="relative z-20 mt-8 lg:mt-6 max-w-[740px]">
          <FeatureHighlights />
        </div>
      </div>

      {/* Flowing Curved Cyan/Purple/White Wave Transition into Featured Books */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 bottom-[-1px] z-20 overflow-hidden leading-none"
      >
        {/* Soft luminous cyan & purple edge glow beneath the hero */}
        <div className="absolute inset-x-0 bottom-2 h-16 bg-gradient-to-r from-cyan-400/25 via-fuchsia-500/20 to-cyan-400/25 blur-2xl" />
        <svg
          viewBox="0 0 1440 112"
          preserveAspectRatio="none"
          className="relative block h-14 sm:h-20 lg:h-[96px] w-full"
        >
          <defs>
            <linearGradient id="kqm-wave-rim" x1="0%" y1="0%" x2="100%" y2="0%">
              <stop offset="0%" stopColor="#38BDF8" stopOpacity="0.65" />
              <stop offset="50%" stopColor="#A855F7" stopOpacity="0.55" />
              <stop offset="100%" stopColor="#38BDF8" stopOpacity="0.65" />
            </linearGradient>
          </defs>

          {/* Backlit translucent wave layer */}
          <path
            d="M0,48 C280,96 560,6 920,52 C1180,86 1340,42 1440,22 L1440,112 L0,112 Z"
            fill="rgba(56, 189, 248, 0.22)"
          />
          <path
            d="M0,62 C320,104 620,18 980,62 C1210,90 1355,48 1440,34 L1440,112 L0,112 Z"
            fill="rgba(168, 85, 247, 0.16)"
          />
          {/* Luminous glowing crest stroke */}
          <path
            d="M0,64 C320,106 625,22 990,66 C1225,94 1360,52 1440,38"
            fill="none"
            stroke="url(#kqm-wave-rim)"
            strokeWidth="3"
          />
          {/* Foreground Light Lavender/White Wave */}
          <path
            d="M0,66 C320,108 625,24 990,68 C1225,96 1360,54 1440,40 L1440,112 L0,112 Z"
            className="fill-[#F3F6FF] dark:fill-[#0C162B]"
          />
        </svg>
      </div>
    </section>
  );
}
