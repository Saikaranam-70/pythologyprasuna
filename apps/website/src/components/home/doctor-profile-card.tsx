import Image from "next/image";
import Link from "next/link";
import { Star } from "lucide-react";
import { BRAND } from "@/lib/brand";
import { cn } from "@/lib/utils";

interface DoctorProfileCardProps {
  /** Easily replaceable portrait prop if client uploads a new cut/photo later */
  portraitSrc?: string | null;
  className?: string;
}

export function DoctorProfileCard({
  portraitSrc = BRAND.doctor.portrait,
  className,
}: DoctorProfileCardProps) {
  return (
    <Link
      href="/about"
      className={cn(
        "group relative flex items-center justify-between gap-4 rounded-xl border border-[#F0BD47]/75 bg-[#061438]/92 px-4 sm:px-5 py-3.5 text-white backdrop-blur-md shadow-[0_16px_40px_rgba(2,8,28,0.85),0_0_22px_rgba(240,189,71,0.2)] transition-all duration-200 hover:-translate-y-0.5 hover:border-[#FFD666]",
        className
      )}
    >
      <div className="min-w-0 space-y-0.5">
        <p className="font-sans text-lg sm:text-[20px] font-bold tracking-tight text-white leading-tight group-hover:text-[#F6C84C] transition-colors">
          {BRAND.doctor.name}
        </p>
        <p className="text-xs sm:text-[13px] font-semibold text-[#F6C84C]">
          {BRAND.doctor.qualifications}
        </p>
        <p className="text-[11px] sm:text-xs font-medium text-[#D6E2FF]">
          {BRAND.doctor.designation}
        </p>
        <div className="pt-1.5 flex items-center gap-1.5 text-[11px] sm:text-xs font-medium text-white/95">
          <Star className="h-3.5 w-3.5 shrink-0 fill-[#F6C84C] text-[#F6C84C]" />
          <span className="truncate">{BRAND.doctor.teachingExperience}</span>
        </div>
      </div>

      {/* Replaceable Circular Portrait with Golden Ring */}
      <div className="relative h-[74px] w-[74px] sm:h-[88px] sm:w-[88px] shrink-0 overflow-hidden rounded-full border-[3px] border-[#F6C84C] bg-gradient-to-b from-[#E8EEF6] to-[#CFD9E8] ring-2 ring-[#061438] shadow-[0_8px_20px_rgba(0,0,0,0.45)]">
        {portraitSrc ? (
          <Image
            src={portraitSrc}
            alt={BRAND.doctor.portraitAlt}
            fill
            sizes="88px"
            priority
            className="object-cover object-top"
          />
        ) : (
          <div className="flex h-full w-full items-center justify-center font-serif text-xl font-bold text-[#101E34]">
            SK
          </div>
        )}
      </div>
    </Link>
  );
}
