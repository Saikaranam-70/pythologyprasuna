import type { Metadata } from "next";
import { Suspense } from "react";
import { BookCatalogBrowser } from "@/components/catalog/book-catalog-browser";
import { BookCardSkeleton } from "@/components/ui/skeleton-card";
import { fetchBooks, fetchPublishedCategories } from "@/lib/api/catalog";

export const metadata: Metadata = {
  title: "New Releases & Latest Editions",
  description: "Latest pathology textbooks, clinical handbooks, and study resources published by Dr. Siva Kumar.",
  alternates: { canonical: "/new-releases" },
  openGraph: {
    title: "New Releases | Knowledge of Quantum Medicine",
    description: "Newly published educational medical editions by Dr. Siva Kumar.",
  },
};

export const revalidate = 15;

export default async function NewReleasesPage() {
  const [books, categories] = await Promise.all([
    fetchBooks({ newRelease: true, sort: "newest", size: 12 }),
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
        basePath="/new-releases"
        eyebrow="Latest Publications"
        heading="New Releases"
        subheading="Newly released digital editions and clinical study volumes crafted by Dr. Siva Kumar."
      />
    </Suspense>
  );
}
