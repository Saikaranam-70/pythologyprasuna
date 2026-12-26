"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import {
  ArrowRight,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Crown,
  Layers,
} from "lucide-react";
import type { Book } from "@/lib/types/publishing";
import { computeDiscountPercent, formatPriceMinor, cn } from "@/lib/utils";

const SAMPLE_FEATURED_BOOKS: Book[] = [
  {
    id: "sample-cytopathology",
    slug: "diagnostic-cytopathology-handbook",
    title: "Diagnostic Cytopathology Handbook",
    subtitle: "A Practical Approach",
    authors: [{ id: "dr-siva", slug: "dr-siva-kumar", name: "Dr. Siva Kumar" }],
    categories: [
      {
        id: "cat-pathology",
        slug: "pathology",
        name: "Pathology",
        publishedBookCount: 2,
        displayOrder: 1,
      },
    ],
    publisher: "Knowledge of Quantum Medicine",
    language: "English",
    synopsis:
      "Structured cytopathology reference designed for quick revision and clinical clarity.",
    highlights: [],
    tags: [],
    priceMinor: 89900,
    discountPriceMinor: 74900,
    currency: "INR",
    ratingAvg: 4.9,
    reviewCount: 0,
    previewEnabled: false,
    isFeatured: true,
    isBestseller: false,
    format: "PDF",
  },
  {
    id: "sample-histopathology",
    slug: "systemic-histopathology-practical-manual",
    title: "Systemic Histopathology Practical Manual",
    subtitle: "Microscopic Patterns & Key Findings",
    authors: [{ id: "dr-siva", slug: "dr-siva-kumar", name: "Dr. Siva Kumar" }],
    categories: [
      {
        id: "cat-medical-edu",
        slug: "medical-education",
        name: "Medical Education",
        publishedBookCount: 2,
        displayOrder: 2,
      },
    ],
    publisher: "Knowledge of Quantum Medicine",
    language: "English",
    synopsis:
      "Concise practical guide covering systemic histopathology findings for medical learners.",
    highlights: [],
    tags: [],
    priceMinor: 99900,
    discountPriceMinor: 79900,
    currency: "INR",
    ratingAvg: 4.8,
    reviewCount: 0,
    previewEnabled: false,
    isFeatured: true,
    isBestseller: true,
    format: "PDF",
  },
];

function resolveCoverUrl(raw?: string | null): string | null {
  const trimmed = raw?.trim();
  if (!trimmed) return null;
  if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed;
  const fallback =
    process.env.NODE_ENV === "production"
      ? "https://api.pathologyprasuna.com/api/v1"
      : "http://localhost:8080/api/v1";
  const origin = (process.env.NEXT_PUBLIC_API_URL || fallback)
    .replace(/\/api\/v1\/?$/, "")
    .replace(/\/$/, "");
  return trimmed.startsWith("/") ? `${origin}${trimmed}` : `${origin}/${trimmed}`;
}

function FeaturedBookCoverThumb({
  book,
  toneIndex,
}: {
  book: Book;
  toneIndex: number;
}) {
  const [failed, setFailed] = useState(false);
  const src = resolveCoverUrl(book.coverUrl);

  if (src && !failed) {
    return (
      <div className="relative aspect-[2/2.8] w-[86px] sm:w-[104px] shrink-0 overflow-hidden rounded-r-lg rounded-l-[3px] border border-[#CBD5E1] bg-[#0B1F4B] shadow-[0_12px_24px_-6px_rgba(15,30,61,0.38)]">
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img
          src={src}
          alt={book.title}
          onError={() => setFailed(true)}
          className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-[1.03]"
        />
      </div>
    );
  }

  const isEmerald = toneIndex % 2 === 0;
  return (
    <div
      className={cn(
        "relative aspect-[2/2.8] w-[86px] sm:w-[104px] shrink-0 overflow-hidden rounded-r-lg rounded-l-[3px] p-2.5 pl-3 text-white shadow-[0_12px_24px_-6px_rgba(15,30,61,0.42)] select-none flex flex-col justify-between",
        isEmerald
          ? "bg-gradient-to-br from-[#0D7D5C] via-[#085A45] to-[#05352E] border border-emerald-400/35"
          : "bg-gradient-to-br from-[#1C4EC4] via-[#133893] to-[#0B205C] border border-blue-400/35"
      )}
    >
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-y-0 left-0 w-2 bg-gradient-to-r from-black/45 via-white/15 to-transparent"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -bottom-4 -right-4 h-16 w-16 rounded-full bg-fuchsia-400/30 blur-md"
      />
      <div className="relative z-10 space-y-1">
        <span className="block text-[6.5px] font-semibold uppercase tracking-wider text-white/75">
          KQM Series
        </span>
        <p className="font-serif text-[11px] font-bold leading-tight text-white line-clamp-4">
          {book.title}
        </p>
      </div>
      <p className="relative z-10 text-[7.5px] font-medium text-white/85 truncate">
        {book.authors[0]?.name || "Dr. Siva Kumar"}
      </p>
    </div>
  );
}

export function FeaturedBookCard({
  book,
  index,
  isSample = false,
}: {
  book: Book;
  index: number;
  isSample?: boolean;
}) {
  const discountPct = computeDiscountPercent(
    book.priceMinor,
    book.discountPriceMinor
  );
  const effectivePrice = book.discountPriceMinor ?? book.priceMinor;
  const href = isSample ? "/books" : `/books/${encodeURIComponent(book.slug)}`;

  return (
    <article className="group flex flex-col sm:flex-row items-stretch justify-between gap-4 sm:gap-5 rounded-2xl border border-[#D8E1F4] dark:border-[#2B416D] bg-gradient-to-br from-white via-[#FAFBFD] to-[#EEF3FE] dark:from-[#111F3B] dark:via-[#152546] dark:to-[#182B52] p-4 sm:p-5 shadow-[0_12px_32px_-8px_rgba(16,38,94,0.12)] dark:shadow-[0_14px_34px_-8px_rgba(2,8,24,0.6)] transition-all duration-200 hover:-translate-y-0.5 hover:border-[#B6C7EB] dark:hover:border-[#F5C542]/55 hover:shadow-[0_18px_38px_-10px_rgba(16,38,94,0.18)]">
      {/* Left: Cover + Badges + Title */}
      <div className="flex items-center gap-4 min-w-0 flex-1">
        <Link href={href} className="shrink-0">
          <FeaturedBookCoverThumb book={book} toneIndex={index} />
        </Link>

        <div className="min-w-0 flex-1 space-y-2">
          <div className="flex flex-wrap items-center gap-1.5">
            {discountPct > 0 && (
              <span className="inline-flex items-center rounded-full bg-[#DC2626] px-2.5 py-0.5 text-[10px] font-bold tracking-wide text-white">
                {discountPct}% OFF
              </span>
            )}
            {book.isBestseller ? (
              <span className="inline-flex items-center gap-1 rounded-full border border-[#D5DFF5] bg-[#EEF3FF] dark:bg-[#1E325D] dark:border-blue-400/30 px-2.5 py-0.5 text-[10px] font-bold text-[#1E3A8A] dark:text-blue-200">
                <Crown className="h-3 w-3 text-[#D97706]" />
                Bestseller
              </span>
            ) : (
              <span className="inline-flex items-center rounded-full border border-[#D5DFF5] bg-[#EEF3FF] dark:bg-[#1E325D] dark:border-blue-400/30 px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wider text-[#1E3A8A] dark:text-blue-200">
                JSS EDITION
              </span>
            )}
          </div>

          <Link href={href}>
            <h3 className="font-serif text-[16px] sm:text-[18px] font-bold leading-snug text-[#0F1E3D] dark:text-white group-hover:text-[#1D4ED8] dark:group-hover:text-[#F5C542] transition-colors line-clamp-2">
              {book.title}
            </h3>
          </Link>
        </div>
      </div>

      {/* Right: Price, In Stock & Blue View Details CTA */}
      <div className="flex sm:flex-col items-center sm:items-end justify-between sm:justify-center gap-2.5 pt-3 sm:pt-0 border-t sm:border-t-0 border-[#E2E8F5] dark:border-white/10 shrink-0">
        <div className="sm:text-right space-y-0.5">
          <div className="flex items-baseline gap-2 sm:justify-end">
            <span className="font-sans text-[22px] sm:text-[24px] font-extrabold tracking-tight text-[#0F1E3D] dark:text-white">
              {formatPriceMinor(effectivePrice, book.currency || "INR")}
            </span>
            {book.discountPriceMinor &&
              book.discountPriceMinor < book.priceMinor && (
                <span className="text-xs font-medium text-[#64748B] dark:text-slate-400 line-through">
                  {formatPriceMinor(book.priceMinor, book.currency || "INR")}
                </span>
              )}
          </div>
          <div className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#15803D] dark:text-emerald-400">
            <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
            <span>In Stock</span>
          </div>
        </div>

        <Link
          href={href}
          className="inline-flex items-center gap-1.5 rounded-full bg-gradient-to-r from-[#2563EB] to-[#1D4ED8] px-4 py-2 text-xs font-semibold text-white shadow-[0_6px_16px_rgba(37,99,235,0.34)] transition-all duration-200 hover:brightness-110 hover:shadow-[0_8px_20px_rgba(37,99,235,0.5)] whitespace-nowrap"
        >
          <span>View Book Details</span>
          <ArrowRight className="h-3.5 w-3.5" />
        </Link>
      </div>
    </article>
  );
}

export function BookCarousel({
  books,
  isSample = false,
}: {
  books: Book[];
  isSample?: boolean;
}) {
  const [cardsPerView, setCardsPerView] = useState(2);
  const [pageIndex, setPageIndex] = useState(0);

  useEffect(() => {
    const updateView = () => {
      setCardsPerView(window.innerWidth >= 1024 ? 2 : 1);
    };
    updateView();
    window.addEventListener("resize", updateView);
    return () => window.removeEventListener("resize", updateView);
  }, []);

  const totalPages = Math.max(1, Math.ceil(books.length / cardsPerView));
  const safePageIndex = Math.min(pageIndex, totalPages - 1);

  const visibleStart = safePageIndex * cardsPerView;
  const visibleBooks = books.slice(visibleStart, visibleStart + cardsPerView);

  const goPrev = () => {
    setPageIndex((prev) => (prev <= 0 ? totalPages - 1 : prev - 1));
  };

  const goNext = () => {
    setPageIndex((prev) => (prev >= totalPages - 1 ? 0 : prev + 1));
  };

  return (
    <div className="space-y-5">
      <div className="relative flex items-center gap-3">
        {/* Left Carousel Arrow */}
        <button
          type="button"
          onClick={goPrev}
          aria-label="Previous featured books"
          className="hidden sm:inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-[#D4DFF2] dark:border-[#2E4675] bg-white dark:bg-[#17284B] text-[#1E3A8A] dark:text-[#E2ECFF] shadow-md transition-all hover:scale-105 hover:border-[#2563EB] dark:hover:border-[#F5C542] hover:text-[#2563EB] dark:hover:text-[#F5C542] cursor-pointer"
        >
          <ChevronLeft className="h-4 w-4" />
        </button>

        {/* Visible Cards (2 on lg desktop, 1 on mobile/tablet) */}
        <div className="grid flex-1 grid-cols-1 lg:grid-cols-2 gap-5 min-w-0">
          {visibleBooks.map((book, idx) => (
            <FeaturedBookCard
              key={book.id}
              book={book}
              index={visibleStart + idx}
              isSample={isSample}
            />
          ))}
        </div>

        {/* Right Carousel Arrow */}
        <button
          type="button"
          onClick={goNext}
          aria-label="Next featured books"
          className="hidden sm:inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-[#D4DFF2] dark:border-[#2E4675] bg-white dark:bg-[#17284B] text-[#1E3A8A] dark:text-[#E2ECFF] shadow-md transition-all hover:scale-105 hover:border-[#2563EB] dark:hover:border-[#F5C542] hover:text-[#2563EB] dark:hover:text-[#F5C542] cursor-pointer"
        >
          <ChevronRight className="h-4 w-4" />
        </button>
      </div>

      {/* Pagination Dots + Mobile Prev/Next Row */}
      <div className="flex items-center justify-center gap-3">
        <button
          type="button"
          onClick={goPrev}
          aria-label="Previous featured book"
          className="sm:hidden inline-flex h-8 w-8 items-center justify-center rounded-full border border-[#D4DFF2] dark:border-[#2E4675] bg-white dark:bg-[#17284B] text-[#1E3A8A] dark:text-[#E2ECFF] shadow-xs cursor-pointer"
        >
          <ChevronLeft className="h-4 w-4" />
        </button>

        <div className="flex items-center gap-2" role="tablist" aria-label="Featured book slides">
          {Array.from({ length: Math.max(totalPages, 1) }).map((_, dotIdx) => {
            const active = dotIdx === safePageIndex;
            return (
              <button
                key={dotIdx}
                type="button"
                role="tab"
                aria-selected={active}
                aria-label={`Slide ${dotIdx + 1}`}
                onClick={() => setPageIndex(dotIdx)}
                className={cn(
                  "h-2 rounded-full transition-all duration-200 cursor-pointer",
                  active
                    ? "w-6 bg-[#1E3A8A] dark:bg-[#F5C542]"
                    : "w-2 bg-[#B6C5E3] dark:bg-[#334B78] hover:bg-[#7D97CB] dark:hover:bg-[#5B7AB2]"
                )}
              />
            );
          })}
        </div>

        <button
          type="button"
          onClick={goNext}
          aria-label="Next featured book"
          className="sm:hidden inline-flex h-8 w-8 items-center justify-center rounded-full border border-[#D4DFF2] dark:border-[#2E4675] bg-white dark:bg-[#17284B] text-[#1E3A8A] dark:text-[#E2ECFF] shadow-xs cursor-pointer"
        >
          <ChevronRight className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
}

export function FeaturedBooks({ books }: { books: Book[] }) {
  const isSample = books.length === 0;
  const displayBooks = isSample ? SAMPLE_FEATURED_BOOKS : books;

  return (
    <section className="relative bg-gradient-to-b from-[#F3F6FF] via-[#EDF2FD] to-[#E6ECF9] dark:from-[#0C162B] dark:via-[#0F1B33] dark:to-[#111F3A] py-8 sm:py-11 border-b border-[#D9E2F5] dark:border-[#1E2E4E]">
      <div className="mx-auto max-w-[1380px] px-4 sm:px-6 lg:px-8 space-y-6">
        {/* Section Heading matching Reference Screenshot */}
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div className="flex items-start gap-3">
            <span className="mt-1 flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-[#D6E0F5] bg-white text-[#BA182B] shadow-xs dark:bg-[#162749] dark:border-blue-400/25">
              <Layers className="h-5 w-5" />
            </span>
            <div>
              <span className="block text-xs font-semibold tracking-wide text-[#1D4ED8] dark:text-cyan-300">
                Curated Catalog
              </span>
              <h2 className="font-serif text-2xl sm:text-3xl lg:text-[2.15rem] font-bold tracking-tight text-[#0F1E3D] dark:text-white leading-tight">
                Featured{" "}
                <span className="text-[#BA182B] dark:text-[#FF5A6E]">Books</span>
              </h2>
            </div>
          </div>

          <Link
            href="/books"
            className="self-start sm:self-auto inline-flex items-center gap-1.5 rounded-full border border-[#E7B6BE] bg-white dark:bg-[#17284B] dark:border-rose-400/50 px-5 py-2 text-xs sm:text-sm font-semibold text-[#BA182B] dark:text-rose-200 shadow-xs transition-all hover:border-[#BA182B] hover:bg-rose-50 dark:hover:bg-rose-500/20"
          >
            <span>View All Books</span>
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>

        <BookCarousel books={displayBooks} isSample={isSample} />
      </div>
    </section>
  );
}
