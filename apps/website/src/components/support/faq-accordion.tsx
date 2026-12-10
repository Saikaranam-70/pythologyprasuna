"use client";

import React, { useState } from "react";
import { ChevronDown } from "lucide-react";
import { cn } from "@/lib/utils";

export interface FaqEntry {
  question: string;
  answer: string;
  category: string;
}

export function FaqAccordion({ items }: { items: FaqEntry[] }) {
  const [openIndex, setOpenIndex] = useState<number | null>(0);

  return (
    <div className="space-y-3.5">
      {items.map((item, idx) => {
        const open = openIndex === idx;
        return (
          <div
            key={item.question}
            className={cn(
              "rounded-2xl border bg-surface overflow-hidden shadow-card transition-colors",
              open ? "border-gold/60" : "border-line"
            )}
          >
            <button
              type="button"
              onClick={() => setOpenIndex(open ? null : idx)}
              aria-expanded={open}
              className="flex w-full items-center justify-between gap-4 px-6 py-5 text-left cursor-pointer hover:bg-subtle/40 transition-colors"
            >
              <div>
                <span className="text-[10px] font-bold uppercase tracking-[0.16em] text-crimson block mb-1">
                  {item.category}
                </span>
                <span className="font-serif text-base sm:text-lg font-bold text-ink leading-snug">
                  {item.question}
                </span>
              </div>
              <ChevronDown
                className={cn(
                  "h-5 w-5 shrink-0 text-ink-muted transition-transform duration-200",
                  open && "rotate-180 text-crimson"
                )}
              />
            </button>
            {open && (
              <div className="border-t border-line px-6 py-4 font-reading text-base leading-relaxed text-ink-secondary bg-canvas/60">
                {item.answer}
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}
