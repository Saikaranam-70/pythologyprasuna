import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import { cn } from "@/lib/utils";

const badgeVariants = cva(
  "inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-semibold tracking-wide transition-colors",
  {
    variants: {
      variant: {
        default: "bg-subtle text-ink-secondary border border-line",
        crimson: "bg-crimson text-white border border-crimson",
        crimsonSoft: "bg-crimson/10 text-crimson border border-crimson/25",
        gold: "bg-gold/15 text-[#9A6E1B] dark:text-gold-soft border border-gold/40",
        goldSolid: "bg-[#172844] text-gold-soft border border-gold/50",
        navy: "bg-navy text-white border border-gold/30",
        royal: "bg-royal/10 text-royal border border-royal/25",
        success: "bg-success/10 text-success border border-success/25",
      },
    },
    defaultVariants: {
      variant: "default",
    },
  }
);

export interface BadgeProps
  extends React.HTMLAttributes<HTMLSpanElement>,
    VariantProps<typeof badgeVariants> {}

export function Badge({ className, variant, ...props }: BadgeProps) {
  return <span className={cn(badgeVariants({ variant, className }))} {...props} />;
}
