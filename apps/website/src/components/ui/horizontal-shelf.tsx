"use client";

import React, { useRef } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";

interface HorizontalShelfProps {
  children: React.ReactNode;
  itemCount: number;
  label?: string;
}

export function HorizontalShelf({
  children,
  itemCount,
  label = "items",
}: HorizontalShelfProps) {
  const scrollerRef = useRef<HTMLDivElement>(null);

  const scrollByAmount = (direction: "prev" | "next") => {
    const el = scrollerRef.current;
    if (!el) return;
    const distance = Math.max(el.clientWidth * 0.78, 300);
    el.scrollBy({
      left: direction === "next" ? distance : -distance,
      behavior: "smooth",
    });
  };

  return (
    <div className="relative group/shelf">
      {itemCount > 1 && (
        <>
          <button
            type="button"
            onClick={() => scrollByAmount("prev")}
            aria-label={`Scroll ${label} left`}
            className="hidden lg:flex absolute -left-4 top-1/2 z-20 h-10 w-10 -translate-y-1/2 items-center justify-center rounded-full border border-line-strong bg-surface text-ink shadow-md hover:border-gold hover:text-crimson transition-all cursor-pointer"
          >
            <ChevronLeft className="h-4 w-4" />
          </button>
          <button
            type="button"
            onClick={() => scrollByAmount("next")}
            aria-label={`Scroll ${label} right`}
            className="hidden lg:flex absolute -right-4 top-1/2 z-20 h-10 w-10 -translate-y-1/2 items-center justify-center rounded-full border border-line-strong bg-surface text-ink shadow-md hover:border-gold hover:text-crimson transition-all cursor-pointer"
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        </>
      )}

      <div
        ref={scrollerRef}
        className="flex gap-4 sm:gap-5 overflow-x-auto pb-2 snap-x snap-mandatory [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
      >
        {children}
      </div>
    </div>
  );
}
