import type { MetadataRoute } from "next";
import { BRAND } from "@/lib/brand";
import { fetchBooks } from "@/lib/api/catalog";

export const dynamic = "force-dynamic";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const staticRoutes = [
    "",
    "/about",
    "/books",
    "/categories",
    "/bestsellers",
    "/new-releases",
    "/contact",
    "/faqs",
    "/support",
    "/privacy-policy",
    "/terms-and-conditions",
    "/refund-policy",
  ].map((route) => ({
    url: `${BRAND.siteUrl}${route}`,
    lastModified: new Date(),
    changeFrequency: "weekly" as const,
    priority: route === "" ? 1 : 0.8,
  }));

  const booksPage = await fetchBooks({ size: 100 });
  const bookRoutes = booksPage.items.map((book) => ({
    url: `${BRAND.siteUrl}/books/${book.slug}`,
    lastModified: new Date(),
    changeFrequency: "weekly" as const,
    priority: 0.9,
  }));

  return [...staticRoutes, ...bookRoutes];
}
