import Link from "next/link";
import { BookOpen } from "lucide-react";
import { BRAND } from "@/lib/brand";

export function AnnouncementBar() {
  return (
    <div className="w-full border-b border-blue-400/15 bg-[#04091B] px-3 py-1.5 text-center text-[11px] sm:text-xs font-medium tracking-wide text-[#CBD7F0]">
      <div className="mx-auto flex max-w-[1380px] flex-wrap items-center justify-center gap-x-2 gap-y-0.5 leading-snug">
        <span className="inline-flex items-center gap-1.5">
          <BookOpen
            className="h-3.5 w-3.5 shrink-0 text-[#F5C542]"
            aria-hidden="true"
          />
          <span>
            Official Publishing House of{" "}
            <strong className="font-semibold text-white">
              {BRAND.doctor.name}, {BRAND.doctor.qualifications}
            </strong>
          </span>
        </span>
        <span aria-hidden="true" className="hidden sm:inline text-white/30">
          |
        </span>
        <span>
          Read eBooks Exclusively on the{" "}
          <Link
            href="/#jss-app"
            className="font-bold text-[#F5C542] transition-colors hover:text-[#FFD966] underline-offset-2 hover:underline"
          >
            {BRAND.mobileAppName} App
          </Link>
        </span>
      </div>
    </div>
  );
}
