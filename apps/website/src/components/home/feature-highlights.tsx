import { BookOpen, CloudDownload, Crown, Smartphone } from "lucide-react";

const HIGHLIGHTS = [
  {
    title: "Digital Editions",
    subtitle: "Curated Academic Books",
    icon: BookOpen,
    iconBg:
      "bg-gradient-to-br from-[#7C3AED]/70 to-[#4C1D95]/90 border-purple-300/45 text-purple-100 shadow-[0_0_16px_rgba(147,51,234,0.5)]",
  },
  {
    title: "JSS Mobile Reader",
    subtitle: "Online Access & Offline Study",
    icon: Smartphone,
    iconBg:
      "bg-gradient-to-br from-[#2563EB]/75 to-[#1E3A8A]/90 border-blue-300/45 text-blue-100 shadow-[0_0_16px_rgba(59,130,246,0.5)]",
  },
  {
    title: "Exclusive to JSS",
    subtitle: "Purchase & Read in App",
    icon: Crown,
    iconBg:
      "bg-gradient-to-br from-[#D97706]/80 to-[#92400E]/90 border-amber-300/50 text-amber-100 shadow-[0_0_16px_rgba(245,158,11,0.5)]",
  },
  {
    title: "Instant Access",
    subtitle: "Read Anywhere, Anytime",
    icon: CloudDownload,
    iconBg:
      "bg-gradient-to-br from-[#16A34A]/75 to-[#14532D]/90 border-emerald-300/45 text-emerald-100 shadow-[0_0_16px_rgba(34,197,94,0.45)]",
  },
] as const;

export function FeatureHighlights() {
  return (
    <div className="grid grid-cols-2 lg:grid-cols-4 gap-3.5 sm:gap-5 pt-2">
      {HIGHLIGHTS.map((item) => {
        const Icon = item.icon;
        return (
          <div key={item.title} className="flex items-center gap-3 min-w-0">
            <span
              className={`flex h-9 w-9 sm:h-10 sm:w-10 shrink-0 items-center justify-center rounded-xl border ${item.iconBg}`}
            >
              <Icon className="h-4 w-4 sm:h-[18px] sm:w-[18px]" />
            </span>
            <div className="min-w-0">
              <p className="text-xs sm:text-[13.5px] font-bold text-white leading-tight truncate">
                {item.title}
              </p>
              <p className="text-[10.5px] sm:text-[11px] font-medium text-[#B8CAEE] leading-snug line-clamp-1">
                {item.subtitle}
              </p>
            </div>
          </div>
        );
      })}
    </div>
  );
}
