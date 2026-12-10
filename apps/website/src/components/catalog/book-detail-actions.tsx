"use client";

import React, { useState } from "react";
import Link from "next/link";
import { Smartphone, Eye, X, ArrowRight } from "lucide-react";
import type { Book } from "@/lib/types/publishing";
import { Button } from "@/components/ui/button";
import { BRAND } from "@/lib/brand";

export function BookDetailActions({ book }: { book: Book }) {
  const [previewOpen, setPreviewOpen] = useState(false);

  return (
    <div className="space-y-3">
      <div className="rounded-xl border border-gold/40 bg-navy-elevated/90 p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 text-white">
        <div className="space-y-1">
          <p className="font-serif text-base font-bold text-white flex items-center gap-2">
            <Smartphone className="h-4 w-4 text-gold-soft" />
            Available Exclusively on the {BRAND.mobileAppName} App
          </p>
          <p className="text-xs leading-relaxed text-[#C9D2E0]">
            Purchase this edition and read securely inside the {BRAND.mobileAppName} mobile app on Android &amp; iOS.
          </p>
        </div>
        <div className="flex flex-wrap gap-2.5 shrink-0">
          <Link href="/#jss-app">
            <Button variant="gold" size="md">
              <Smartphone className="h-4 w-4" /> Open in {BRAND.mobileAppName}
              <ArrowRight className="h-3.5 w-3.5" />
            </Button>
          </Link>
          {book.previewEnabled && (
            <Button variant="outlineDark" size="md" onClick={() => setPreviewOpen(true)}>
              <Eye className="h-4 w-4" /> Read Excerpt
            </Button>
          )}
        </div>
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
