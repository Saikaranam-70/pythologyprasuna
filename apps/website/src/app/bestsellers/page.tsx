import type { Metadata } from "next";
import { Suspense } from "react";
import { BookCatalogBrowser } from "@/components/catalog/book-catalog-browser";
import { BookCardSkeleton } from "@/components/ui/skeleton-card";
import { fetchBooks, fetchPublishedCategories } from "@/lib/api/catalog";

export const metadata: Metadata = {
  title: "Bestsellers",
  description: "Top educational books from Knowledge of Quantum Medicine.",
  alternates: { canonical: "/bestsellers" },
};

export const dynamic = "force-dynamic";

export default async function BestsellersPage() {
  const [books, categories] = await Promise.all([
    fetchBooks({ bestseller: true, sort: "bestseller", size: 12 }),
    fetchPublishedCategories(),
  ]);

  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <BookCardSkeleton key={i} />
          ))}
        </div>
      }
    >
      <BookCatalogBrowser
        initialBooks={books}
        categories={categories}
        basePath="/bestsellers"
        eyebrow="Reader Favorites"
        heading="Bestselling Books"
        subheading="Most widely studied pathology textbooks and digital reference guides from Knowledge of Quantum Medicine."
      />
    </Suspense>
  );
}
