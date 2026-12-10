import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";
import { cn } from "@/lib/utils";

const buttonVariants = cva(
  "inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-lg text-sm font-semibold transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-gold focus-visible:ring-offset-2 focus-visible:ring-offset-canvas disabled:pointer-events-none disabled:opacity-50 cursor-pointer active:scale-[0.99]",
  {
    variants: {
      variant: {
        primary:
          "bg-crimson text-white hover:bg-crimson-hover shadow-sm hover:shadow-md",
        navy:
          "bg-navy text-white hover:bg-navy-elevated border border-gold/30 shadow-sm",
        secondary:
          "bg-royal text-white hover:opacity-90 shadow-sm",
        gold:
          "bg-gold text-navy hover:bg-gold-soft shadow-sm",
        outline:
          "border border-line-strong bg-surface text-ink hover:border-gold/70 hover:bg-subtle/60 shadow-xs",
        outlineDark:
          "border border-white/20 bg-white/5 text-white hover:bg-white/12 hover:border-gold/60",
        ghost:
          "text-ink-secondary hover:bg-subtle hover:text-ink",
        link:
          "text-crimson underline-offset-4 hover:underline p-0 h-auto",
      },
      size: {
        sm: "h-9 px-3.5 text-xs",
        md: "h-11 px-5 text-sm",
        lg: "h-12 px-7 text-[15px]",
        icon: "h-10 w-10",
      },
    },
    defaultVariants: {
      variant: "primary",
      size: "md",
    },
  }
);

export interface ButtonProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement>,
    VariantProps<typeof buttonVariants> {}

export const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant, size, ...props }, ref) => (
    <button
      ref={ref}
      className={cn(buttonVariants({ variant, size, className }))}
      {...props}
    />
  )
);
Button.displayName = "Button";

export { buttonVariants };
