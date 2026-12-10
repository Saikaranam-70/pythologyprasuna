import Link from "next/link";
import { BookOpen } from "lucide-react";
import { Card } from "./card";
import { Button } from "./button";

interface EmptyStateProps {
  title: string;
  description: string;
  primaryAction?: { label: string; href: string };
  secondaryAction?: { label: string; href: string };
  children?: React.ReactNode;
}

export function EmptyState({
  title,
  description,
  primaryAction,
  secondaryAction,
  children,
}: EmptyStateProps) {
  return (
    <Card className="border-line-strong/80 bg-surface p-8 sm:p-12 text-center">
      <div className="mx-auto max-w-lg space-y-4">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full border border-gold/35 bg-subtle text-crimson">
          <BookOpen className="h-6 w-6" />
        </div>
        <h2 className="font-serif text-2xl font-bold text-ink">{title}</h2>
        <p className="text-sm sm:text-base leading-relaxed text-ink-muted">
          {description}
        </p>
        {(primaryAction || secondaryAction || children) && (
          <div className="flex flex-wrap items-center justify-center gap-3 pt-2">
            {children}
            {primaryAction && (
              <Link href={primaryAction.href}>
                <Button variant="primary" size="sm">
                  {primaryAction.label}
                </Button>
              </Link>
            )}
            {secondaryAction && (
              <Link href={secondaryAction.href}>
                <Button variant="outline" size="sm">
                  {secondaryAction.label}
                </Button>
              </Link>
            )}
          </div>
        )}
      </div>
    </Card>
  );
}
