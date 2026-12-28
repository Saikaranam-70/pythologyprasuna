import type { MetadataRoute } from "next";
import { BRAND } from "@/lib/brand";

export default function robots(): MetadataRoute.Robots {
  return {
    rules: [
      {
        userAgent: "*",
        allow: "/",
        disallow: ["/account", "/cart", "/checkout", "/search", "/app-preview", "/api/"],
      },
    ],
    host: BRAND.siteUrl,
    sitemap: `${BRAND.siteUrl}/sitemap.xml`,
  };
}
