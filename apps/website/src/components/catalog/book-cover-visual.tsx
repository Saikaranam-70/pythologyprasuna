"use client";

import React, { useState } from "react";
import { BookOpen } from "lucide-react";
import { cn } from "@/lib/utils";

interface BookCoverVisualProps {
  title: string;
  author?: string;
  format?: string;
  coverUrl?: string | null;
  badgeLabel?: string;
  size?: "sm" | "md" | "lg" | "hero";
  className?: string;
  priority?: boolean;
}

function resolveWebsiteCoverUrl(rawUrl?: string | null): string | null {
  const trimmed = rawUrl?.trim();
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

export function BookCoverVisual({
  title,
  author = "Dr. Siva Kumar",
  format = "BOOK",
  coverUrl,
  badgeLabel,
  size = "md",
  className,
}: BookCoverVisualProps) {
  const [imgFailed, setImgFailed] = useState(false);
  const resolvedCover = resolveWebsiteCoverUrl(coverUrl);

  if (resolvedCover && !imgFailed) {
    return (
      <div
        className={cn(
          "relative aspect-[2/3] overflow-hidden rounded-r-lg rounded-l-[3px] border border-gold/40 bg-navy shadow-book",
          className
        )}
      >
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img
          src={resolvedCover}
          alt={title}
          onError={() => setImgFailed(true)}
          className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-[1.03]"
        />
      </div>
    );
  }

  const isCompact = size === "sm";
  const isHero = size === "hero";
  const isLarge = size === "lg";

  return (
    <div
      className={cn(
        "relative aspect-[2/3] select-none overflow-hidden rounded-r-lg rounded-l-[3px] border border-gold/55 bg-gradient-to-br from-[#162947] via-[#101E34] to-[#0B1526] text-[#F5F0E7] shadow-book",
        !isCompact && "border-r-[4px] border-r-[#E5D3AE]/85",
        className
      )}
    >
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-y-0 left-0 w-3 bg-gradient-to-r from-black/45 via-white/10 to-transparent"
      />
      <div
        aria-hidden="true"
        className={cn(
          "pointer-events-none absolute rounded-[4px] border border-gold/45",
          isCompact ? "inset-2" : "inset-3"
        )}
      />

      <div
        className={cn(
          "relative z-10 flex h-full flex-col items-center justify-between text-center",
          isCompact ? "px-3 py-3.5" : isLarge || isHero ? "px-6 py-7" : "px-4 py-5"
        )}
      >
        <div className="flex w-full items-center justify-between gap-1 text-[9px] font-semibold uppercase tracking-[0.16em] text-gold-soft/90">
          {badgeLabel ? (
            <span className="rounded-full border border-gold/45 bg-gold/10 px-2 py-0.5 text-[8px] font-bold tracking-wider text-gold-soft">
              {badgeLabel}
            </span>
          ) : (
            <span />
          )}
          <span className={cn(isCompact ? "text-[7px]" : "text-[9px]")}>
            {format || "BOOK"} Edition
          </span>
        </div>

        <div className="my-auto flex flex-col items-center space-y-2.5">
          <div
            className={cn(
              "flex items-center justify-center rounded-full border border-gold/40 bg-gold/10 text-gold-soft",
              isCompact ? "h-6 w-6" : isHero || isLarge ? "h-11 w-11" : "h-8 w-8"
            )}
          >
            <BookOpen className={cn(isCompact ? "h-3 w-3" : isHero || isLarge ? "h-5 w-5" : "h-4 w-4")} />
          </div>
          <p
            className={cn(
              "font-serif font-semibold leading-snug text-[#F7F1E3] tracking-tight",
              isCompact
                ? "text-[11px] line-clamp-4"
                : isLarge || isHero
                ? "text-lg sm:text-xl line-clamp-5"
                : "text-sm sm:text-[15px] line-clamp-4"
            )}
          >
            {title}
          </p>
        </div>

        <div className="w-full space-y-1.5">
          <div className="mx-auto h-[1px] w-10 bg-gold/50" />
          <p
            className={cn(
              "font-medium tracking-wide text-gold-soft/90 truncate",
              isCompact ? "text-[9px]" : "text-[11px]"
            )}
          >
            {author}
          </p>
        </div>
      </div>
    </div>
  );
}
