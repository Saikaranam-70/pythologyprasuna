import Image from "next/image";
import Link from "next/link";
import { cn } from "@/lib/utils";

export interface ShowcaseBookProps {
  theme: "blue" | "purple";
  seriesLabel: string;
  title: string;
  subtitle: string;
  editionLabel: string;
  author: string;
  qualifications: string;
  /** Replace temporary CSS placeholder cover with actual uploaded book artwork anytime */
  coverImageSrc?: string | null;
  href?: string;
  className?: string;
}

export function ShowcaseBookPlaceholder({
  theme,
  seriesLabel,
  title,
  subtitle,
  editionLabel,
  author,
  qualifications,
  coverImageSrc,
  href = "/books",
  className,
}: ShowcaseBookProps) {
  const isBlue = theme === "blue";

  const coverContent = coverImageSrc ? (
    <div
      className={cn(
        "relative aspect-[2/2.72] w-full overflow-hidden rounded-r-xl rounded-l-[4px] border border-white/25 shadow-[0_24px_44px_-10px_rgba(2,8,28,0.88)]",
        className
      )}
    >
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img
        src={coverImageSrc}
        alt={title}
        className="h-full w-full object-cover"
      />
    </div>
  ) : (
    <div
      className={cn(
        "group relative aspect-[2/2.82] w-full overflow-hidden rounded-r-xl rounded-l-[4px] text-white select-none transition-transform duration-300 hover:-translate-y-1.5",
        isBlue
          ? "bg-gradient-to-br from-[#0E8AE8] via-[#0A4DB8] to-[#061B5E] border border-cyan-300/35 shadow-[0_24px_45px_-10px_rgba(3,12,48,0.9),0_0_24px_rgba(37,99,235,0.28)]"
          : "bg-gradient-to-br from-[#BE1DB1] via-[#7A1496] to-[#2C085E] border border-fuchsia-300/35 shadow-[0_24px_45px_-10px_rgba(12,4,40,0.9),0_0_24px_rgba(192,38,211,0.28)]",
        className
      )}
    >
      {/* Hardcover 3D left spine groove & sheen */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-y-0 left-0 w-3.5 bg-gradient-to-r from-black/50 via-white/20 to-transparent"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-y-0 left-3.5 w-[1px] bg-white/15"
      />
      {/* Top specular gloss reflection */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -top-12 -right-10 h-44 w-44 rounded-full bg-white/10 blur-2xl"
      />
      {/* Subtle geometric CSS molecular accents */}
      <div
        aria-hidden="true"
        className={cn(
          "pointer-events-none absolute -bottom-8 -right-8 h-32 w-32 rounded-full border-2",
          isBlue ? "border-cyan-300/25 bg-cyan-400/10" : "border-fuchsia-300/25 bg-fuchsia-400/10"
        )}
      />
      <div
        aria-hidden="true"
        className={cn(
          "pointer-events-none absolute bottom-10 right-6 h-10 w-10 rounded-full border",
          isBlue ? "border-cyan-200/30 bg-cyan-300/10" : "border-pink-200/30 bg-pink-300/10"
        )}
      />

      {/* Inner Editorial Typography */}
      <div className="relative z-10 flex h-full flex-col justify-between p-3.5 pl-4 sm:p-4 sm:pl-5">
        <div className="space-y-1.5 sm:space-y-2">
          <div className="border-b border-white/25 pb-1.5">
            <p className="text-[9px] sm:text-[10px] font-semibold tracking-wide text-white/90">
              {seriesLabel}
            </p>
          </div>

          <h3 className="font-sans text-[13px] sm:text-[16px] xl:text-[17.5px] font-bold leading-[1.16] tracking-tight text-white drop-shadow-xs">
            {title}
          </h3>

          <p className="text-[8px] sm:text-[9.5px] font-medium leading-snug text-white/80">
            {subtitle}
          </p>
        </div>

        <div className="space-y-1.5 sm:space-y-2 pt-1">
          <span className="inline-block rounded-sm bg-[#F8CA34] px-2 py-0.5 text-[8px] sm:text-[9px] font-extrabold tracking-wider uppercase text-[#09183C] shadow-xs">
            {editionLabel}
          </span>

          <div className="border-t border-white/15 pt-1.5">
            <p className="text-[10.5px] sm:text-[12px] font-bold text-white leading-tight">
              {author}
            </p>
            <p className="text-[8px] sm:text-[9.5px] font-medium text-white/80">
              {qualifications}
            </p>
          </div>
        </div>
      </div>
    </div>
  );

  return href ? (
    <Link href={href} className="block focus-visible:outline-none">
      {coverContent}
    </Link>
  ) : (
    coverContent
  );
}

interface BookShowcaseProps {
  blueCoverSrc?: string | null;
  purpleCoverSrc?: string | null;
  primaryBookHref?: string;
  secondaryBookHref?: string;
}

export function BookShowcase({
  blueCoverSrc,
  purpleCoverSrc,
  primaryBookHref = "/books",
  secondaryBookHref = "/books",
}: BookShowcaseProps) {
  return (
    <div className="relative flex flex-col items-center w-full max-w-[470px] xl:max-w-[520px] mx-auto">
      {/* Ambient aura behind books */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute top-4 h-64 w-80 rounded-full bg-blue-500/25 blur-3xl animate-kqm-glow"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute bottom-10 h-28 w-[90%] rounded-full bg-amber-400/25 blur-2xl"
      />

      {/* Two Large Vertical Hardcover Books angled in opposite 3D directions */}
      <div className="relative z-10 grid grid-cols-2 items-end gap-3.5 sm:gap-5 px-4 sm:px-6 w-full max-w-[395px] sm:max-w-[445px]">
        <div
          className="relative"
          style={{ transform: "perspective(820px) rotateY(18deg)" }}
        >
          <ShowcaseBookPlaceholder
            theme="blue"
            seriesLabel="A Textbook Series in Pathology"
            title="High-Yield Pathology Revision Compendium"
            subtitle="Basic Concepts | Core Algorithms | Tables"
            editionLabel="FIRST EDITION"
            author="Dr. Siva Kumar"
            qualifications="MD (Pathology)"
            coverImageSrc={blueCoverSrc}
            href={primaryBookHref}
          />
          <div
            aria-hidden="true"
            className="mx-auto -mt-1.5 h-3 w-[88%] rounded-full bg-black/55 blur-sm"
          />
        </div>

        <div
          className="relative"
          style={{ transform: "perspective(820px) rotateY(-18deg)" }}
        >
          <ShowcaseBookPlaceholder
            theme="purple"
            seriesLabel="A Textbook Series in Pathology"
            title="Immunopathology & Molecular Diagnostics"
            subtitle="Mechanisms | Applications | Illustrations"
            editionLabel="FIRST EDITION"
            author="Dr. Siva Kumar"
            qualifications="MD (Pathology)"
            coverImageSrc={purpleCoverSrc}
            href={secondaryBookHref}
          />
          <div
            aria-hidden="true"
            className="mx-auto -mt-1.5 h-3 w-[88%] rounded-full bg-black/55 blur-sm"
          />
        </div>
      </div>

      {/* Supplied Golden & Royal Blue Podium */}
      <div className="relative z-[8] -mt-5 sm:-mt-6 w-full">
        <Image
          src="/assets/hero/podium.png"
          alt="Golden academic publishing display podium"
          width={1024}
          height={385}
          priority
          className="h-auto w-full object-contain drop-shadow-[0_18px_36px_rgba(3,10,36,0.85)]"
        />
      </div>
    </div>
  );
}
