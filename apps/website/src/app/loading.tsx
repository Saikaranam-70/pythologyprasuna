import { BookCardSkeleton } from "@/components/ui/skeleton-card";

export default function RouteLoading() {
  return (
    <div className="min-h-[65vh]">
      {/* Immediate top progress shimmer bar so navbar clicks give instant visual transition */}
      <div className="h-0.5 w-full overflow-hidden bg-subtle">
        <div className="h-full w-1/2 animate-pulse bg-gradient-to-r from-crimson via-gold to-crimson" />
      </div>

      <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-8">
        <div className="space-y-3 animate-pulse">
          <div className="h-3.5 w-32 rounded bg-subtle" />
          <div className="h-9 w-72 max-w-full rounded-lg bg-subtle" />
          <div className="h-4 w-96 max-w-full rounded bg-subtle" />
        </div>

        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, idx) => (
            <BookCardSkeleton key={idx} />
          ))}
        </div>
      </div>
    </div>
  );
}
