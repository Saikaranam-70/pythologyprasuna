"use client";

import React from "react";
import Link from "next/link";
import Image from "next/image";
import { ArrowRight, BookOpen, Lock, ShoppingBag, Trash2 } from "lucide-react";
import { useCart } from "@/components/providers/cart-provider";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { formatPriceMinor } from "@/lib/utils";
import { BRAND } from "@/lib/brand";

export default function CartPage() {
  const { items, removeItem, clearCart, subtotalMinor, discountMinor, totalMinor } = useCart();

  return (
    <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8 space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 border-b border-line pb-5">
        <div>
          <span className="text-xs font-bold uppercase tracking-[0.18em] text-crimson">
            Digital Library Checkout
          </span>
          <h1 className="font-serif text-3xl sm:text-4xl font-bold text-ink mt-1">
            Your Reading Cart ({items.length})
          </h1>
        </div>
        {items.length > 0 && (
          <button
            type="button"
            onClick={clearCart}
            className="text-xs font-semibold text-ink-muted hover:text-crimson transition-colors self-start sm:self-auto cursor-pointer"
          >
            Clear Cart
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <Card className="border-gold/35 bg-surface p-10 sm:p-14 text-center space-y-5 shadow-card">
          <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-2xl border border-gold/35 bg-subtle text-crimson">
            <ShoppingBag className="h-7 w-7" />
          </div>
          <h2 className="font-serif text-2xl font-bold text-ink">
            Your Cart Is Empty
          </h2>
          <p className="mx-auto max-w-md text-sm leading-relaxed text-ink-secondary">
            Select digital editions from Knowledge of Quantum Medicine. Complete payment here via Razorpay with your email address, then log in to the{" "}
            <strong className="text-ink">{BRAND.mobileAppName}</strong> mobile app to read immediately.
          </p>
          <div className="pt-2">
            <Link href="/books">
              <Button variant="primary" size="lg">
                <BookOpen className="h-4 w-4" /> Explore Books <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>
          </div>
        </Card>
      ) : (
        <div className="grid gap-8 lg:grid-cols-12 items-start">
          <div className="lg:col-span-8 space-y-4">
            {items.map((item) => {
              const effectivePrice = item.discountPriceMinor ?? item.priceMinor;
              return (
                <Card
                  key={item.bookId}
                  className="p-4 sm:p-5 flex items-center justify-between gap-4 border-line bg-surface shadow-card"
                >
                  <div className="flex items-center gap-4 min-w-0">
                    <div className="relative h-24 w-16 shrink-0 overflow-hidden rounded-md border border-line bg-navy">
                      {item.coverUrl ? (
                        <Image
                          src={item.coverUrl}
                          alt={item.title}
                          fill
                          sizes="64px"
                          className="object-cover"
                        />
                      ) : (
                        <div className="flex h-full w-full items-center justify-center text-gold-soft">
                          <BookOpen className="h-5 w-5" />
                        </div>
                      )}
                    </div>
                    <div className="min-w-0 space-y-1">
                      <Badge variant="gold" className="text-[10px]">
                        Digital Edition
                      </Badge>
                      <Link
                        href={`/books/${encodeURIComponent(item.slug)}`}
                        className="block font-serif text-lg font-bold text-ink hover:text-crimson transition-colors line-clamp-2"
                      >
                        {item.title}
                      </Link>
                      <p className="text-xs text-ink-muted">{item.authorName}</p>
                    </div>
                  </div>

                  <div className="flex items-center gap-4 shrink-0">
                    <div className="text-right">
                      <p className="font-serif text-xl font-bold text-ink">
                        {formatPriceMinor(effectivePrice, item.currency)}
                      </p>
                      {item.discountPriceMinor && item.discountPriceMinor < item.priceMinor && (
                        <p className="text-xs text-ink-muted line-through">
                          {formatPriceMinor(item.priceMinor, item.currency)}
                        </p>
                      )}
                    </div>
                    <button
                      type="button"
                      onClick={() => removeItem(item.bookId)}
                      aria-label={`Remove ${item.title}`}
                      className="rounded-lg p-2 text-ink-muted hover:bg-subtle hover:text-danger transition-colors cursor-pointer"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </Card>
              );
            })}
          </div>

          <Card className="lg:col-span-4 border-gold/40 bg-surface p-6 space-y-5 shadow-card">
            <h2 className="font-serif text-xl font-bold text-ink border-b border-line pb-3">
              Order Summary
            </h2>
            <div className="space-y-2.5 text-sm">
              <div className="flex justify-between text-ink-secondary">
                <span>Subtotal ({items.length} editions)</span>
                <span>{formatPriceMinor(subtotalMinor, items[0].currency)}</span>
              </div>
              {discountMinor > 0 && (
                <div className="flex justify-between text-success font-medium">
                  <span>Catalog Savings</span>
                  <span>-{formatPriceMinor(discountMinor, items[0].currency)}</span>
                </div>
              )}
              <div className="border-t border-line pt-3 flex justify-between items-baseline">
                <span className="font-semibold text-ink">Total Payable</span>
                <span className="font-serif text-2xl font-bold text-crimson">
                  {formatPriceMinor(totalMinor, items[0].currency)}
                </span>
              </div>
            </div>

            <Link href="/checkout" className="block">
              <Button variant="primary" size="lg" className="w-full">
                Proceed to Razorpay Checkout <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>

            <div className="flex items-center justify-center gap-1.5 text-xs text-ink-muted pt-1">
              <Lock className="h-3.5 w-3.5 text-success" />
              <span>UPI, Cards &amp; NetBanking powered by Razorpay</span>
            </div>
          </Card>
        </div>
      )}
    </div>
  );
}
