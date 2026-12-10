import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { cn } from "@/lib/utils";

interface SectionHeadingProps {
  eyebrow: string;
  title: string;
  subtitle?: string;
  ctaLabel?: string;
  ctaHref?: string;
  align?: "left" | "center";
  tone?: "crimson" | "gold" | "royal";
  className?: string;
}

export function SectionHeading({
  eyebrow,
  title,
  subtitle,
  ctaLabel,
  ctaHref,
  align = "left",
  tone = "crimson",
  className,
}: SectionHeadingProps) {
  const eyebrowTone =
    tone === "gold"
      ? "text-gold"
      : tone === "royal"
      ? "text-royal"
      : "text-crimson";

  if (align === "center") {
    return (
      <div className={cn("mx-auto max-w-2xl text-center space-y-2.5", className)}>
        <span className={cn("block text-[11px] font-bold uppercase tracking-[0.18em]", eyebrowTone)}>
          {eyebrow}
        </span>
        <h2 className="font-serif text-3xl sm:text-4xl font-bold tracking-tight text-ink">
          {title}
        </h2>
        {subtitle && (
          <p className="text-sm sm:text-base leading-relaxed text-ink-muted">
            {subtitle}
          </p>
        )}
      </div>
    );
  }

  return (
    <div
      className={cn(
        "flex flex-col sm:flex-row sm:items-end justify-between gap-4",
        className
      )}
    >
      <div className="space-y-1.5">
        <span className={cn("block text-[11px] font-bold uppercase tracking-[0.18em]", eyebrowTone)}>
          {eyebrow}
        </span>
        <h2 className="font-serif text-2xl sm:text-3xl lg:text-[2rem] font-bold tracking-tight text-ink">
          {title}
        </h2>
        {subtitle && (
          <p className="max-w-2xl text-sm sm:text-base text-ink-muted">
            {subtitle}
          </p>
        )}
      </div>
      {ctaLabel && ctaHref && (
        <Link
          href={ctaHref}
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-crimson hover:text-crimson-hover transition-colors group shrink-0"
        >
          <span>{ctaLabel}</span>
          <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-0.5" />
        </Link>
      )}
    </div>
  );
}
