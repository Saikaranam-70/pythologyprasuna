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
  subtitleText?: string;
}

export function BrandLogo({
  variant = "horizontal",
  href = "/",
  className,
  showSubtitle = true,
  tone = "default",
  subtitleText,
}: BrandLogoProps) {
  const isDark = tone === "onDark";
  const titleColor = isDark
    ? "text-white group-hover:text-[#F5C542]"
    : "text-ink group-hover:text-crimson";
  const subtitleColor = isDark ? "text-[#8FA9DB]" : "text-ink-muted";

  const content = (
    <span
      className={cn(
        "inline-flex items-center gap-2.5 sm:gap-3 group min-w-0 max-w-full",
        className
      )}
    >
      <span
        className={cn(
          "relative shrink-0 overflow-hidden rounded-full transition-transform duration-200 group-hover:scale-[1.03]",
          isDark
            ? "border border-[#F5C542]/70 bg-[#081537] shadow-[0_0_16px_rgba(245,197,66,0.28)]"
            : "border border-gold/55 bg-white shadow-xs",
          variant === "crest"
            ? "h-14 w-14"
            : variant === "compact"
            ? "h-9 w-9"
            : "h-10 w-10 sm:h-11 sm:w-11"
        )}
      >
        <Image
          src={variant === "crest" ? BRAND.logo.primary : BRAND.logo.compact}
          alt={BRAND.logo.alt}
          fill
          sizes={variant === "crest" ? "56px" : "44px"}
          className={cn("object-contain", isDark ? "p-0.5 rounded-full" : "p-0.5")}
          priority
        />
      </span>

      {variant !== "compact" && (
        <span className="flex flex-col justify-center leading-[1.08] min-w-0">
          {isDark ? (
            <>
              <span
                className={cn(
                  "font-serif text-[12.5px] sm:text-[14px] font-bold tracking-[0.04em] transition-colors whitespace-nowrap",
                  titleColor
                )}
              >
                KNOWLEDGE OF
              </span>
              <span
                className={cn(
                  "font-serif text-[12.5px] sm:text-[14px] font-bold tracking-[0.04em] transition-colors whitespace-nowrap",
                  titleColor
                )}
              >
                QUANTUM MEDICINE
              </span>
            </>
          ) : (
            <span
              className={cn(
                "font-serif text-[12px] sm:text-[13.5px] font-bold tracking-[0.04em] transition-colors truncate",
                titleColor
              )}
            >
              KNOWLEDGE OF QUANTUM MEDICINE
            </span>
          )}
          {showSubtitle && (
            <span
              className={cn(
                "mt-0.5 text-[7.5px] sm:text-[8.5px] font-semibold tracking-[0.11em] uppercase truncate",
                subtitleColor
              )}
            >
              {subtitleText ||
                `${BRAND.doctor.name} • ${BRAND.doctor.qualifications}`}
            </span>
          )}
        </span>
      )}
    </span>
  );

  if (!href) return content;

  return (
    <Link
      href={href}
      aria-label="Knowledge of Quantum Medicine Home"
      className="min-w-0 shrink"
    >
      {content}
    </Link>
  );
}
