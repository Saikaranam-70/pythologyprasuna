import Image from "next/image";
import Link from "next/link";
import { BRAND } from "@/lib/brand";
import { cn } from "@/lib/utils";

interface BrandLogoProps {
  variant?: "horizontal" | "compact" | "crest";
  href?: string;
  className?: string;
  showSubtitle?: boolean;
  tone?: "default" | "onDark";
}

export function BrandLogo({
  variant = "horizontal",
  href = "/",
  className,
  showSubtitle = true,
  tone = "default",
}: BrandLogoProps) {
  const titleColor =
    tone === "onDark"
      ? "text-white group-hover:text-gold-soft"
      : "text-ink group-hover:text-crimson";
  const subtitleColor =
    tone === "onDark" ? "text-white/70" : "text-ink-muted";

  const content = (
    <span className={cn("inline-flex items-center gap-2 sm:gap-2.5 group min-w-0 max-w-full", className)}>
      <span
        className={cn(
          "relative shrink-0 overflow-hidden rounded-full border border-gold/55 bg-white shadow-xs transition-transform duration-200 group-hover:scale-[1.03]",
          variant === "crest" ? "h-14 w-14" : variant === "compact" ? "h-9 w-9" : "h-9 w-9 sm:h-10 sm:w-10"
        )}
      >
        <Image
          src={variant === "crest" ? BRAND.logo.primary : BRAND.logo.compact}
          alt={BRAND.logo.alt}
          fill
          sizes={variant === "crest" ? "56px" : "40px"}
          className="object-contain p-0.5"
          priority
        />
      </span>

      {variant !== "compact" && (
        <span className="flex flex-col justify-center leading-tight min-w-0">
          <span
            className={cn(
              "font-serif text-[11px] sm:text-[13px] font-bold tracking-[0.02em] sm:tracking-[0.03em] truncate transition-colors",
              titleColor
            )}
          >
            KNOWLEDGE OF QUANTUM MEDICINE
          </span>
          {showSubtitle && (
            <span
              className={cn(
                "text-[8.5px] sm:text-[9.5px] font-medium tracking-[0.08em] sm:tracking-[0.12em] uppercase truncate",
                subtitleColor
              )}
            >
              {BRAND.doctor.name} &bull; {BRAND.doctor.qualifications}
            </span>
          )}
        </span>
      )}
    </span>
  );

  if (!href) return content;

  return (
    <Link href={href} aria-label="Knowledge of Quantum Medicine Home" className="min-w-0 shrink">
      {content}
    </Link>
  );
}
