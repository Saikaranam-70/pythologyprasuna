"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import {
  LayoutGrid,
  List,
  Search,
  SlidersHorizontal,
  X,
} from "lucide-react";
import type { Book, BookCategory, PaginatedResponse } from "@/lib/types/publishing";
import { BookCard } from "./book-card";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { EmptyState } from "@/components/ui/empty-state";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { apiFetch } from "@/lib/api/client";
import { BRAND } from "@/lib/brand";
import { cn } from "@/lib/utils";

interface BookCatalogBrowserProps {
  initialBooks: PaginatedResponse<Book>;
  categories: BookCategory[];
  basePath?: string;
  eyebrow?: string;
  heading: string;
  subheading: string;
}

export function BookCatalogBrowser({
  initialBooks,
  categories,
  basePath = "/books",
  eyebrow = BRAND.shortName,
  heading,
  subheading,
}: BookCatalogBrowserProps) {
  const router = useRouter();
  const searchParams = useSearchParams();

  const [viewMode, setViewMode] = useState<"grid" | "list">("grid");
  const [query, setQuery] = useState(searchParams.get("q") || "");
  const [suggestions, setSuggestions] = useState<{ title: string; slug: string }[]>([]);
  const [showFilters, setShowFilters] = useState(false);

  const selectedCategory = searchParams.get("category") || "";
  const selectedSort = searchParams.get("sort") || "featured";
  const selectedRating = searchParams.get("minRating") || "";
  const maxPrice = searchParams.get("maxPrice") || "";

  useEffect(() => {
    const trimmed = query.trim();
    if (trimmed.length < 2) {
      return;
    }
    const timer = setTimeout(async () => {
      const res = await apiFetch<{ title: string; slug: string }[]>(
        `/books/suggestions?q=${encodeURIComponent(trimmed)}`
      );
      if (res.success && res.data) {
        setSuggestions(res.data.slice(0, 5));
      }
    }, 240);
    return () => clearTimeout(timer);
  }, [query]);

  const updateParam = (key: string, value: string) => {
    const params = new URLSearchParams(searchParams.toString());
    if (value) {
      params.set(key, value);
    } else {
      params.delete(key);
    }
    params.delete("page");
    const qs = params.toString();
    router.push(qs ? `${basePath}?${qs}` : basePath);
  };

  const resetAll = () => {
    setQuery("");
    setSuggestions([]);
    router.push(basePath);
  };

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    setSuggestions([]);
    updateParam("q", query.trim());
  };

  const hasActiveFilters = Boolean(query || selectedCategory || selectedRating || maxPrice);

  return (
    <div>
      {/* Warm Cream Catalog Header Band */}
      <section className="border-b border-line bg-subtle/70">
        <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-12 lg:px-8 space-y-4">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: heading },
            ]}
          />
          <div className="space-y-2">
            <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
              {eyebrow}
            </span>
            <h1 className="font-serif text-3xl sm:text-4xl lg:text-[2.6rem] font-bold text-ink tracking-tight">
              {heading}
            </h1>
            <p className="max-w-2xl text-sm sm:text-base leading-relaxed text-ink-muted">
              {subheading}
            </p>
          </div>

          {/* Quick Category Pills */}
          {categories.length > 0 && (
            <div className="flex flex-wrap items-center gap-2 pt-2">
              <button
                type="button"
                onClick={() => updateParam("category", "")}
                className={cn(
                  "rounded-full px-3.5 py-1.5 text-xs font-semibold transition-colors cursor-pointer border",
                  !selectedCategory
                    ? "bg-navy text-white border-navy"
                    : "bg-surface text-ink-secondary border-line hover:border-gold/60"
                )}
              >
                All Disciplines
              </button>
              {categories.map((cat) => {
                const active = selectedCategory === cat.slug;
                return (
                  <button
                    key={cat.id}
                    type="button"
                    onClick={() => updateParam("category", active ? "" : cat.slug)}
                    className={cn(
                      "rounded-full px-3.5 py-1.5 text-xs font-semibold transition-colors cursor-pointer border",
                      active
                        ? "bg-crimson text-white border-crimson"
                        : "bg-surface text-ink-secondary border-line hover:border-gold/60"
                    )}
                  >
                    {cat.name} ({cat.publishedBookCount})
                  </button>
                );
              })}
            </div>
          )}
        </div>
      </section>

      <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-8">
        {/* Search + Filter Controls Toolbar */}
        <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div className="relative flex-1 max-w-xl">
            <form onSubmit={handleSearch} className="flex gap-2">
              <div className="relative flex-1">
                <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-muted" />
                <Input
                  type="search"
                  value={query}
                  onChange={(e) => {
                    const val = e.target.value;
                    setQuery(val);
                    if (val.trim().length < 2) setSuggestions([]);
                  }}
                  placeholder="Search by book title, pathology topic, ISBN, or author..."
                  className="pl-10 pr-8"
                />
                {query && (
                  <button
                    type="button"
                    aria-label="Clear search"
                    onClick={() => {
                      setQuery("");
                      setSuggestions([]);
                      if (searchParams.get("q")) updateParam("q", "");
                    }}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 rounded p-1 text-ink-muted hover:text-ink cursor-pointer"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>
              <Button type="submit" variant="primary">
                Search
              </Button>
            </form>

            {suggestions.length > 0 && (
              <ul className="absolute z-20 mt-1.5 w-full rounded-xl border border-gold/40 bg-surface shadow-xl divide-y divide-line overflow-hidden">
                {suggestions.map((item) => (
                  <li key={item.slug}>
                    <Link
                      href={`/books/${item.slug}`}
                      onClick={() => setSuggestions([])}
                      className="block px-4 py-3 text-sm font-medium text-ink hover:bg-subtle hover:text-crimson transition-colors"
                    >
                      {item.title}
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <Button
              type="button"
              variant={showFilters ? "navy" : "outline"}
              size="sm"
              onClick={() => setShowFilters((p) => !p)}
            >
              <SlidersHorizontal className="h-4 w-4" /> Filters
            </Button>

            <select
              aria-label="Sort books"
              value={selectedSort}
              onChange={(e) => updateParam("sort", e.target.value)}
              className="h-9 rounded-lg border border-line-strong bg-surface px-3 text-xs font-semibold text-ink focus:border-gold focus:outline-none"
            >
              <option value="featured">Sort: Featured</option>
              <option value="newest">Sort: Newest</option>
              <option value="bestseller">Sort: Bestsellers</option>
              <option value="rating">Sort: Highest Rated</option>
              <option value="price_asc">Price: Low to High</option>
              <option value="price_desc">Price: High to Low</option>
            </select>

            <div className="inline-flex rounded-lg border border-line bg-surface p-0.5">
              <button
                type="button"
                onClick={() => setViewMode("grid")}
                aria-label="Grid view"
                className={cn(
                  "rounded-md p-1.5 cursor-pointer transition-colors",
                  viewMode === "grid" ? "bg-navy text-white" : "text-ink-muted hover:text-ink"
                )}
              >
                <LayoutGrid className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={() => setViewMode("list")}
                aria-label="List view"
                className={cn(
                  "rounded-md p-1.5 cursor-pointer transition-colors",
                  viewMode === "list" ? "bg-navy text-white" : "text-ink-muted hover:text-ink"
                )}
              >
                <List className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>

        {/* Expandable Filter Panel */}
        {showFilters && (
          <div className="grid gap-4 rounded-2xl border border-gold/35 bg-surface p-5 sm:grid-cols-4 shadow-card">
            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                Category
              </label>
              <select
                value={selectedCategory}
                onChange={(e) => updateParam("category", e.target.value)}
                className="h-10 w-full rounded-lg border border-line-strong bg-canvas px-3 text-sm text-ink"
              >
                <option value="">All Published Categories</option>
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.slug}>
                    {cat.name} ({cat.publishedBookCount})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                Minimum Rating
              </label>
              <select
                value={selectedRating}
                onChange={(e) => updateParam("minRating", e.target.value)}
                className="h-10 w-full rounded-lg border border-line-strong bg-canvas px-3 text-sm text-ink"
              >
                <option value="">Any Rating</option>
                <option value="4">4+ Stars</option>
                <option value="3">3+ Stars</option>
              </select>
            </div>

            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-ink-muted mb-1.5">
                Max Price (INR)
              </label>
              <select
                value={maxPrice}
                onChange={(e) => updateParam("maxPrice", e.target.value)}
                className="h-10 w-full rounded-lg border border-line-strong bg-canvas px-3 text-sm text-ink"
              >
                <option value="">Any Price</option>
                <option value="50000">Up to &#8377;500</option>
                <option value="100000">Up to &#8377;1,000</option>
                <option value="200000">Up to &#8377;2,000</option>
              </select>
            </div>

            <div className="flex items-end">
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={resetAll}
                className="w-full"
              >
                Reset All Filters
              </Button>
            </div>
          </div>
        )}

        {/* Catalog Grid / List */}
        {initialBooks.items.length > 0 ? (
          <>
            <div className="flex items-center justify-between text-xs text-ink-muted">
              <span>
                Showing <strong className="text-ink">{initialBooks.items.length}</strong>{" "}
                of <strong className="text-ink">{initialBooks.totalItems}</strong> published titles
              </span>
              {hasActiveFilters && (
                <button
                  type="button"
                  onClick={resetAll}
                  className="font-semibold text-crimson hover:underline cursor-pointer"
                >
                  Clear active filters
                </button>
              )}
            </div>

            <div
              className={
                viewMode === "grid"
                  ? "grid gap-6 sm:grid-cols-2 lg:grid-cols-4"
                  : "space-y-4"
              }
            >
              {initialBooks.items.map((book) => (
                <BookCard key={book.id} book={book} layout={viewMode} />
              ))}
            </div>

            {initialBooks.totalPages > 1 && (
              <div className="flex items-center justify-center gap-2 pt-4">
                {Array.from({ length: initialBooks.totalPages }).map((_, idx) => {
                  const pageNum = idx + 1;
                  const active = pageNum === initialBooks.page;
                  return (
                    <Button
                      key={pageNum}
                      variant={active ? "primary" : "outline"}
                      size="sm"
                      onClick={() => {
                        const params = new URLSearchParams(searchParams.toString());
                        params.set("page", String(pageNum));
                        router.push(`${basePath}?${params.toString()}`);
                      }}
                    >
                      {pageNum}
                    </Button>
                  );
                })}
              </div>
            )}
          </>
        ) : (
          <EmptyState
            title="No Published Titles Match Yet"
            description={
              hasActiveFilters
                ? "Try clearing your search term or filters, or explore upcoming releases from Knowledge of Quantum Medicine."
                : `Books authored and curated by ${BRAND.doctor.name} will populate here live as soon as they are published in the Admin Panel.`
            }
            secondaryAction={{ label: `About ${BRAND.doctor.name}`, href: "/about" }}
          >
            {hasActiveFilters && (
              <Button variant="primary" size="sm" onClick={resetAll}>
                Clear Filters &amp; Show All
              </Button>
            )}
          </EmptyState>
        )}
      </div>
    </div>
  );
}
