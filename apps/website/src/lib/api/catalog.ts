import { apiFetch } from "./client";
import type {
  Book,
  BookCategory,
  BookCollection,
  PaginatedResponse,
  PublicCmsPayload,
  VerifiedReview,
} from "../types/publishing";

export interface BookQueryParams {
  q?: string;
  category?: string;
  author?: string;
  minPrice?: number;
  maxPrice?: number;
  minRating?: number;
  sort?: "featured" | "newest" | "price_asc" | "price_desc" | "rating" | "bestseller";
  featured?: boolean;
  bestseller?: boolean;
  newRelease?: boolean;
  page?: number;
  size?: number;
}

const EMPTY_BOOK_PAGE: PaginatedResponse<Book> = {
  items: [],
  page: 1,
  size: 12,
  totalItems: 0,
  totalPages: 0,
};

export async function fetchBooks(params: BookQueryParams = {}): Promise<PaginatedResponse<Book>> {
  const qs = new URLSearchParams();
  if (params.q) qs.set("q", params.q);
  if (params.category) qs.set("category", params.category);
  if (params.author) qs.set("author", params.author);
  if (params.minPrice !== undefined) qs.set("minPrice", String(params.minPrice));
  if (params.maxPrice !== undefined) qs.set("maxPrice", String(params.maxPrice));
  if (params.minRating !== undefined) qs.set("minRating", String(params.minRating));
  if (params.sort) qs.set("sort", params.sort);
  if (params.featured) qs.set("featured", "true");
  if (params.bestseller) qs.set("bestseller", "true");
  if (params.newRelease) qs.set("newRelease", "true");
  qs.set("page", String(params.page ?? 1));
  qs.set("size", String(params.size ?? 12));

  const res = await apiFetch<PaginatedResponse<Book>>(`/books?${qs.toString()}`, {
    next: { revalidate: 15 },
  });
  return res.success && res.data ? res.data : EMPTY_BOOK_PAGE;
}

export async function fetchBookBySlug(slug: string): Promise<Book | null> {
  const res = await apiFetch<Book>(`/books/${encodeURIComponent(slug)}`, {
    next: { revalidate: 15 },
  });
  return res.success ? res.data : null;
}

export async function fetchPublishedCategories(): Promise<BookCategory[]> {
  const res = await apiFetch<BookCategory[]>("/categories", {
    next: { revalidate: 15 },
  });
  if (!res.success || !res.data) return [];
  return res.data.filter((cat) => cat.publishedBookCount > 0);
}

export async function fetchFeaturedCollections(): Promise<BookCollection[]> {
  const res = await apiFetch<BookCollection[]>("/cms/public/COLLECTIONS", {
    next: { revalidate: 15 },
  });
  return res.success && res.data ? res.data : [];
}

export async function fetchApprovedReviews(bookId?: string): Promise<VerifiedReview[]> {
  const path = bookId
    ? `/reviews/book/${encodeURIComponent(bookId)}`
    : "/reviews/recent-verified";
  const res = await apiFetch<VerifiedReview[]>(path, {
    next: { revalidate: 15 },
  });
  return res.success && res.data ? res.data : [];
}

export async function fetchPublicCms(): Promise<PublicCmsPayload> {
  const res = await apiFetch<PublicCmsPayload>("/cms/public/HOME_BUNDLE", {
    next: { revalidate: 15 },
  });
  return res.success && res.data ? res.data : {};
}
