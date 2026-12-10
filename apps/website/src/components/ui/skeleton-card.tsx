export function BookCardSkeleton() {
  return (
    <div className="rounded-2xl border border-line bg-surface p-5 shadow-card animate-pulse space-y-4">
      <div className="aspect-[3/4] w-full rounded-xl bg-subtle" />
      <div className="space-y-2">
        <div className="h-3 w-20 rounded bg-subtle" />
        <div className="h-5 w-4/5 rounded bg-subtle" />
        <div className="h-3.5 w-1/2 rounded bg-subtle" />
      </div>
      <div className="pt-3 border-t border-line space-y-3">
        <div className="flex justify-between">
          <div className="h-6 w-16 rounded bg-subtle" />
          <div className="h-4 w-14 rounded bg-subtle" />
        </div>
        <div className="h-9 w-full rounded-lg bg-subtle" />
      </div>
    </div>
  );
}
