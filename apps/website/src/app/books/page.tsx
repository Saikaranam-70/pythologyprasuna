import type { Metadata } from "next";
import { Suspense } from "react";
import { BookCatalogBrowser } from "@/components/catalog/book-catalog-browser";
import { BookCardSkeleton } from "@/components/ui/skeleton-card";
import { fetchBooks, fetchPublishedCategories } from "@/lib/api/catalog";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: "Explore Books",
  description: `Browse verified medical and educational digital books published by ${BRAND.shortName} and ${BRAND.doctor.name}.`,
  alternates: { canonical: "/books" },
};

export const dynamic = "force-dynamic";

interface BooksPageProps {
  searchParams: Promise<{
    q?: string;
    category?: string;
    author?: string;
    minPrice?: string;
    maxPrice?: string;
    minRating?: string;
    sort?: "featured" | "newest" | "price_asc" | "price_desc" | "rating" | "bestseller";
    page?: string;
  }>;
}

export default async function BooksPage({ searchParams }: BooksPageProps) {
  const sp = await searchParams;
  const [books, categories] = await Promise.all([
    fetchBooks({
      q: sp.q,
      category: sp.category,
      author: sp.author,
      minPrice: sp.minPrice ? Number(sp.minPrice) : undefined,
      maxPrice: sp.maxPrice ? Number(sp.maxPrice) : undefined,
      minRating: sp.minRating ? Number(sp.minRating) : undefined,
      sort: sp.sort,
      page: sp.page ? Number(sp.page) : 1,
      size: 12,
    }),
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
        basePath="/books"
        eyebrow="Complete Digital Library"
        heading="Explore Books"
        subheading={`Browse authoritative medical textbooks and educational editions published by ${BRAND.shortName}.`}
      />
    </Suspense>
  );
}
