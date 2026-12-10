"use client";

import React from "react";
import Link from "next/link";
import Image from "next/image";
import { X, ShoppingBag, Trash2, ArrowRight, BookOpen } from "lucide-react";
import { AnimatePresence, motion } from "framer-motion";
import { useCart } from "@/components/providers/cart-provider";
import { Button } from "@/components/ui/button";
import { formatPriceMinor } from "@/lib/utils";
import { BRAND } from "@/lib/brand";

export function CartDrawer() {
  const { items, isDrawerOpen, setDrawerOpen, removeItem, totalMinor, discountMinor } =
    useCart();

  return (
    <AnimatePresence>
      {isDrawerOpen && (
        <div className="fixed inset-0 z-50 flex justify-end" role="dialog" aria-modal="true" aria-label="Shopping Cart">
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => setDrawerOpen(false)}
            className="fixed inset-0 bg-black/45 backdrop-blur-[2px]"
          />

          <motion.aside
            initial={{ x: "100%" }}
            animate={{ x: 0 }}
            exit={{ x: "100%" }}
            transition={{ type: "spring", damping: 28, stiffness: 300 }}
            className="relative z-10 flex h-full w-full max-w-md flex-col border-l border-line bg-surface shadow-2xl"
          >
            <div className="flex items-center justify-between border-b border-line px-6 py-4">
              <div className="flex items-center gap-2.5">
                <ShoppingBag className="h-5 w-5 text-crimson" />
                <h2 className="font-serif text-lg font-bold text-ink">
                  Your Reading Cart ({items.length})
                </h2>
              </div>
              <button
                type="button"
                onClick={() => setDrawerOpen(false)}
                aria-label="Close cart"
                className="rounded-md p-2 text-ink-muted hover:bg-subtle hover:text-ink transition-colors cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto px-6 py-5">
              {items.length === 0 ? (
                <div className="flex h-full flex-col items-center justify-center text-center py-12">
                  <div className="mb-4 flex h-14 w-14 items-center justify-center rounded-full bg-subtle text-crimson">
                    <BookOpen className="h-7 w-7" />
                  </div>
                  <p className="font-serif text-lg font-semibold text-ink">
                    Your cart is empty
                  </p>
                  <p className="mt-2 max-w-xs text-sm text-ink-secondary">
                    Explore educational publications from Knowledge of Quantum Medicine.
                    Purchased digital books unlock directly in the {BRAND.mobileAppName} mobile app.
                  </p>
                  <Link
                    href="/books"
                    onClick={() => setDrawerOpen(false)}
                    className="mt-6"
                  >
                    <Button variant="primary">Explore Books</Button>
                  </Link>
                </div>
              ) : (
                <ul className="space-y-4">
                  {items.map((item) => {
                    const effectivePrice = item.discountPriceMinor ?? item.priceMinor;
                    return (
                      <li
                        key={item.bookId}
                        className="flex gap-4 rounded-lg border border-line bg-canvas p-3.5"
                      >
                        <div className="relative h-20 w-14 shrink-0 overflow-hidden rounded border border-line bg-subtle">
                          {item.coverUrl ? (
                            <Image
                              src={item.coverUrl}
                              alt={item.title}
                              fill
                              sizes="56px"
                              className="object-cover"
                            />
                          ) : (
                            <div className="flex h-full w-full items-center justify-center text-crimson">
                              <BookOpen className="h-5 w-5" />
                            </div>
                          )}
                        </div>
                        <div className="flex flex-1 flex-col justify-between">
                          <div>
                            <Link
                              href={`/books/${item.slug}`}
                              onClick={() => setDrawerOpen(false)}
                              className="font-serif text-sm font-semibold text-ink hover:text-crimson line-clamp-2"
                            >
                              {item.title}
                            </Link>
                            <p className="mt-0.5 text-xs text-ink-muted">
                              {item.authorName}
                            </p>
                          </div>
                          <div className="mt-2 flex items-center justify-between">
                            <div className="flex items-baseline gap-2">
                              <span className="text-sm font-bold text-ink">
                                {formatPriceMinor(effectivePrice, item.currency)}
                              </span>
                              {item.discountPriceMinor && item.discountPriceMinor < item.priceMinor && (
                                <span className="text-xs text-ink-muted line-through">
                                  {formatPriceMinor(item.priceMinor, item.currency)}
                                </span>
                              )}
                            </div>
                            <button
                              type="button"
                              onClick={() => removeItem(item.bookId)}
                              aria-label={`Remove ${item.title}`}
                              className="rounded p-1.5 text-ink-muted hover:bg-subtle hover:text-danger transition-colors cursor-pointer"
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </div>
                        </div>
                      </li>
                    );
                  })}
                </ul>
              )}
            </div>

            {items.length > 0 && (
              <div className="border-t border-line bg-canvas px-6 py-5 space-y-4">
                {discountMinor > 0 && (
                  <div className="flex items-center justify-between text-xs text-success font-medium">
                    <span>Catalog Savings</span>
                    <span>-{formatPriceMinor(discountMinor, items[0].currency)}</span>
                  </div>
                )}
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium text-ink-secondary">Subtotal</span>
                  <span className="font-serif text-xl font-bold text-ink">
                    {formatPriceMinor(totalMinor, items[0].currency)}
                  </span>
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <Link href="/cart" onClick={() => setDrawerOpen(false)}>
                    <Button variant="outline" className="w-full">
                      View Cart
                    </Button>
                  </Link>
                  <Link href="/checkout" onClick={() => setDrawerOpen(false)}>
                    <Button variant="primary" className="w-full">
                      Checkout <ArrowRight className="h-4 w-4" />
                    </Button>
                  </Link>
                </div>
              </div>
            )}
          </motion.aside>
        </div>
      )}
    </AnimatePresence>
  );
}
