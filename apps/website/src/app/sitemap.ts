import type { MetadataRoute } from "next";
import { BRAND } from "@/lib/brand";
import { fetchBooks, fetchPublishedCategories } from "@/lib/api/catalog";

export const dynamic = "force-dynamic";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const staticEntries: Array<{ path: string; priority: number; freq: "daily" | "weekly" | "monthly" }> = [
    { path: "", priority: 1.0, freq: "daily" },
    { path: "/books", priority: 0.95, freq: "daily" },
    { path: "/about", priority: 0.95, freq: "weekly" },
    { path: "/bestsellers", priority: 0.9, freq: "daily" },
    { path: "/new-releases", priority: 0.9, freq: "daily" },
    { path: "/categories", priority: 0.85, freq: "weekly" },
    { path: "/contact", priority: 0.75, freq: "monthly" },
    { path: "/faqs", priority: 0.75, freq: "monthly" },
    { path: "/support", priority: 0.75, freq: "monthly" },
    { path: "/privacy-policy", priority: 0.4, freq: "monthly" },
    { path: "/terms-and-conditions", priority: 0.4, freq: "monthly" },
    { path: "/refund-policy", priority: 0.4, freq: "monthly" },
  ];

  const staticRoutes: MetadataRoute.Sitemap = staticEntries.map((item) => ({
    url: `${BRAND.siteUrl}${item.path}`,
    lastModified: new Date(),
    changeFrequency: item.freq,
    priority: item.priority,
  }));

  const [booksPage, categories] = await Promise.all([
    fetchBooks({ size: 100 }),
    fetchPublishedCategories(),
  ]);

  const categoryRoutes: MetadataRoute.Sitemap = categories.map((cat) => ({
    url: `${BRAND.siteUrl}/books?category=${encodeURIComponent(cat.slug)}`,
    lastModified: new Date(),
    changeFrequency: "weekly",
    priority: 0.85,
  }));

  const bookRoutes: MetadataRoute.Sitemap = booksPage.items.map((book) => ({
    url: `${BRAND.siteUrl}/books/${book.slug}`,
    lastModified: new Date(),
    changeFrequency: "weekly",
    priority: 0.9,
  }));

  return [...staticRoutes, ...categoryRoutes, ...bookRoutes];
}
