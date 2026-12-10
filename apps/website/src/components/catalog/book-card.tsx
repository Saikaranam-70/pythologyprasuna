"use client";

import React from "react";
import Link from "next/link";
import { Smartphone, Star, ArrowRight } from "lucide-react";
import type { Book } from "@/lib/types/publishing";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { BookCoverVisual } from "@/components/catalog/book-cover-visual";
import { computeDiscountPercent, formatPriceMinor, cn } from "@/lib/utils";

interface BookCardProps {
  book: Book;
  layout?: "grid" | "list" | "featured-horizontal";
}

export function BookCard({ book, layout = "grid" }: BookCardProps) {
  const discountPct = computeDiscountPercent(book.priceMinor, book.discountPriceMinor);
  const effectivePrice = book.discountPriceMinor ?? book.priceMinor;
  const authorName = book.authors.map((a) => a.name).join(", ") || "Dr. Siva Kumar";
  const primaryCategory = book.categories[0]?.name;

  if (layout === "featured-horizontal") {
    return (
      <article className="group flex flex-col sm:flex-row items-stretch justify-between gap-5 rounded-2xl border border-gold/35 bg-navy p-5 sm:p-6 text-white shadow-card transition-all duration-200 hover:border-gold/75 hover:-translate-y-0.5">
        <div className="flex items-center gap-5 min-w-0 flex-1">
          <Link href={`/books/${book.slug}`} className="w-24 sm:w-28 shrink-0">
            <BookCoverVisual
              title={book.title}
              author={authorName}
              format={book.format || "PDF"}
              coverUrl={book.coverUrl}
              badgeLabel={book.isBestseller ? "Bestseller" : "JSS Edition"}
              size="sm"
              className="w-full shadow-lg transition-transform duration-300 group-hover:scale-[1.03]"
            />
          </Link>

          <div className="min-w-0 flex-1 space-y-2">
            <div className="flex flex-wrap items-center gap-1.5">
              {discountPct > 0 && (
                <Badge variant="crimson" className="text-[10px]">
                  {discountPct}% OFF
                </Badge>
              )}
              {book.isBestseller ? (
                <Badge variant="goldSolid" className="text-[10px]">
                  Bestseller
                </Badge>
              ) : (
                <Badge variant="goldSolid" className="text-[10px]">
                  JSS EDITION
                </Badge>
              )}
              <span className="text-[10px] font-semibold uppercase tracking-wider text-white/60">
                Digital Edition
              </span>
            </div>

            <Link href={`/books/${book.slug}`}>
              <h3 className="font-serif text-lg sm:text-xl font-bold leading-snug text-white group-hover:text-gold-soft transition-colors line-clamp-2">
                {book.title}
              </h3>
            </Link>

            <p className="text-xs font-medium text-white/70">{authorName}</p>

            {primaryCategory && (
              <p className="text-[11px] text-gold-soft/85 font-medium">
                {primaryCategory}
              </p>
            )}

            {book.reviewCount > 0 && (
              <div className="flex items-center gap-1.5 text-xs text-white/85 pt-0.5">
                <Star className="h-3.5 w-3.5 fill-gold text-gold" />
                <span className="font-semibold text-white">{book.ratingAvg.toFixed(1)}</span>
                <span className="text-white/65">({book.reviewCount})</span>
              </div>
            )}
          </div>
        </div>

        {/* Right Price & Action Rail */}
        <div className="flex sm:flex-col items-center sm:items-end justify-between sm:justify-center gap-3 sm:border-l sm:border-white/12 sm:pl-5 pt-3 sm:pt-0 border-t border-white/12 sm:border-t-0 shrink-0">
          <div className="sm:text-right space-y-1">
            <div className="flex items-baseline gap-2 sm:justify-end">
              <span className="font-serif text-2xl font-bold text-white">
                {formatPriceMinor(effectivePrice, book.currency || "INR")}
              </span>
              {book.discountPriceMinor && book.discountPriceMinor < book.priceMinor && (
                <span className="text-xs text-white/50 line-through">
                  {formatPriceMinor(book.priceMinor, book.currency || "INR")}
                </span>
              )}
            </div>
            <span className="inline-flex items-center gap-1 text-[11px] font-medium text-gold-soft">
              <Smartphone className="h-3 w-3" /> JSS App
            </span>
          </div>

          <Link href={`/books/${book.slug}`}>
            <Button variant="outlineDark" size="sm" className="px-4">
              View Book Details
            </Button>
          </Link>
        </div>
      </article>
    );
  }

  return (
    <article
      className={cn(
        "group rounded-2xl border border-line bg-surface shadow-card transition-all duration-200 hover:border-gold/60 hover:-translate-y-0.5 hover:shadow-lg overflow-hidden",
        layout === "list" ? "flex flex-col sm:flex-row gap-6 p-5 sm:p-6" : "flex flex-col h-full"
      )}
    >
      <Link
        href={`/books/${book.slug}`}
        className={cn(
          "relative flex items-center justify-center overflow-hidden bg-gradient-to-b from-subtle/80 to-subtle/35",
          layout === "list"
            ? "w-full sm:w-44 shrink-0 rounded-xl p-4"
            : "px-6 py-6"
        )}
      >
        <div className={cn("w-full", layout === "list" ? "max-w-[130px]" : "max-w-[152px]")}>
          <BookCoverVisual
            title={book.title}
            author={authorName}
            format={book.format || "PDF"}
            coverUrl={book.coverUrl}
            badgeLabel={book.isBestseller ? "Bestseller" : undefined}
            size="md"
            className="w-full transition-transform duration-300 group-hover:-translate-y-1"
          />
        </div>

        <div className="absolute left-3 top-3 flex flex-wrap gap-1.5">
          {book.isNewRelease && <Badge variant="navy">New Release</Badge>}
          {discountPct > 0 && <Badge variant="crimson">{discountPct}% Off</Badge>}
        </div>
      </Link>

      <div className={cn("flex flex-1 flex-col justify-between", layout === "grid" ? "p-5 pt-4" : "py-1")}>
        <div>
          <div className="flex items-center justify-between gap-2">
            {primaryCategory ? (
              <span className="text-[11px] font-bold uppercase tracking-wider text-crimson truncate">
                {primaryCategory}
              </span>
            ) : (
              <span className="text-[11px] font-bold uppercase tracking-wider text-gold">
                Digital Edition
              </span>
            )}
            {book.isBestseller && (
              <Badge variant="gold" className="px-2 py-0.5 text-[10px]">
                Bestseller
              </Badge>
            )}
          </div>

          <Link href={`/books/${book.slug}`}>
            <h3 className="mt-1.5 font-serif text-lg font-bold leading-snug text-ink group-hover:text-crimson transition-colors line-clamp-2">
              {book.title}
            </h3>
          </Link>
          <p className="mt-1 text-xs font-medium text-ink-muted">{authorName}</p>

          {layout === "list" && (
            <p className="mt-3 font-reading text-sm leading-relaxed text-ink-secondary line-clamp-2">
              {book.synopsis}
            </p>
          )}

          {book.reviewCount > 0 && (
            <div className="mt-2.5 flex items-center gap-1.5 text-xs text-ink-secondary">
              <Star className="h-3.5 w-3.5 fill-gold text-gold" />
              <span className="font-semibold text-ink">{book.ratingAvg.toFixed(1)}</span>
              <span className="text-ink-muted">({book.reviewCount})</span>
            </div>
          )}
        </div>

        <div className="mt-4 pt-4 border-t border-line space-y-3">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-baseline gap-2">
              <span className="font-serif text-xl font-bold text-ink">
                {formatPriceMinor(effectivePrice, book.currency || "INR")}
              </span>
              {book.discountPriceMinor && book.discountPriceMinor < book.priceMinor && (
                <span className="text-xs text-ink-muted line-through">
                  {formatPriceMinor(book.priceMinor, book.currency || "INR")}
                </span>
              )}
            </div>
            <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-ink-secondary">
              <Smartphone className="h-3.5 w-3.5 text-crimson" /> JSS App
            </span>
          </div>

          <Link href={`/books/${book.slug}`} className="block">
            <Button variant="outline" size="sm" className="w-full group/btn">
              <span>View Book Details</span>
              <ArrowRight className="h-3.5 w-3.5 transition-transform group-hover/btn:translate-x-0.5" />
            </Button>
          </Link>
        </div>
      </div>
    </article>
  );
}
