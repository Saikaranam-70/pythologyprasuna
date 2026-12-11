"use client";

import type { Book } from "@/lib/types/publishing";
import { BookCarousel } from "./featured-books";

export function FeaturedBooksStrip({ books }: { books: Book[] }) {
  return <BookCarousel books={books} />;
}
