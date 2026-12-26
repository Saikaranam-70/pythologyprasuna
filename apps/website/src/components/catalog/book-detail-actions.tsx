"use client";

import React, { useState } from "react";
import Link from "next/link";
import {
  ArrowRight,
  Check,
  Eye,
  Lock,
  ShoppingBag,
  Smartphone,
  X,
} from "lucide-react";
import type { Book } from "@/lib/types/publishing";
import { Button } from "@/components/ui/button";
import { useCart } from "@/components/providers/cart-provider";
import { formatPriceMinor } from "@/lib/utils";
import { BRAND } from "@/lib/brand";

export function BookDetailActions({ book }: { book: Book }) {
  const [previewOpen, setPreviewOpen] = useState(false);
  const { addItem, isInCart, setDrawerOpen } = useCart();

  const effectivePrice = book.discountPriceMinor ?? book.priceMinor;
  const authorName = book.authors.map((a) => a.name).join(", ") || BRAND.doctor.name;
  const inCart = isInCart(book.id);

  const handleAddToCart = () => {
    if (inCart) {
      setDrawerOpen(true);
      return;
    }
    addItem({
      bookId: book.id,
      slug: book.slug,
      title: book.title,
      authorName,
      coverUrl: book.coverUrl,
      priceMinor: book.priceMinor,
      discountPriceMinor: book.discountPriceMinor,
      currency: book.currency || "INR",
    });
  };

  return (
    <div className="space-y-4">
      {/* Primary Purchase & Cart Actions */}
      <div className="flex flex-wrap items-center gap-3">
        <Link href={`/checkout?book=${encodeURIComponent(book.slug)}`} className="flex-1 min-w-[200px]">
          <Button variant="primary" size="lg" className="w-full">
            <span>Buy Now &bull; {formatPriceMinor(effectivePrice, book.currency || "INR")}</span>
            <ArrowRight className="h-4 w-4" />
          </Button>
        </Link>

        <Button
          type="button"
          variant={inCart ? "gold" : "outline"}
          size="lg"
          onClick={handleAddToCart}
          className="min-w-[160px]"
        >
          {inCart ? (
            <>
              <Check className="h-4 w-4" /> View in Cart
            </>
          ) : (
            <>
              <ShoppingBag className="h-4 w-4" /> Add to Cart
            </>
          )}
        </Button>

        {book.previewEnabled && (
          <Button variant="outline" size="lg" onClick={() => setPreviewOpen(true)}>
            <Eye className="h-4 w-4" /> Read Excerpt
          </Button>
        )}
      </div>

      {/* Clear Email-to-JSS Sync Notice */}
      <div className="rounded-xl border border-gold/40 bg-navy-elevated/95 p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 text-white">
        <div className="space-y-1">
          <p className="font-serif text-sm sm:text-base font-bold text-white flex items-center gap-2">
            <Smartphone className="h-4 w-4 text-gold-soft shrink-0" />
            Instant Sync to Your {BRAND.mobileAppName} Mobile Reader
          </p>
          <p className="text-xs leading-relaxed text-[#C9D2E0]">
            Pay securely via Razorpay using your email address. After payment, log in to the{" "}
            <strong className="text-white">{BRAND.mobileAppName}</strong> Android/iOS app with that same email to unlock and read immediately.
          </p>
        </div>
        <span className="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-white/8 px-3 py-1.5 text-[11px] font-semibold text-gold-soft shrink-0 self-start sm:self-center">
          <Lock className="h-3.5 w-3.5" /> Razorpay Secured
        </span>
      </div>

      {previewOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-xs p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Book Excerpt"
        >
          <div className="max-w-2xl w-full rounded-2xl border border-gold/45 bg-surface p-6 sm:p-8 shadow-2xl space-y-5">
            <div className="flex items-start justify-between gap-4 border-b border-line pb-4">
              <div>
                <span className="text-[10px] font-bold uppercase tracking-[0.18em] text-crimson block">
                  Sample Overview
                </span>
                <h3 className="font-serif text-2xl font-bold text-ink mt-0.5">
                  {book.title}
                </h3>
              </div>
              <button
                type="button"
                aria-label="Close excerpt"
                onClick={() => setPreviewOpen(false)}
                className="rounded-lg p-1.5 text-ink-muted hover:bg-subtle hover:text-ink transition-colors cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="max-h-96 overflow-y-auto font-reading text-base leading-relaxed text-ink-secondary space-y-4">
              <p className="text-xs font-sans uppercase tracking-wider text-gold font-bold">
                Synopsis &amp; Study Scope
              </p>
              <p>{book.synopsis}</p>
            </div>
            <div className="pt-3 border-t border-line flex items-center justify-between gap-3">
              <span className="text-xs text-ink-muted">
                Full chapters unlock inside the {BRAND.mobileAppName} mobile reader.
              </span>
              <Button variant="primary" size="sm" onClick={() => setPreviewOpen(false)}>
                Close Preview
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
