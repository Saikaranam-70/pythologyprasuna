import type { Metadata } from "next";
import { fetchBooks, fetchPublishedCategories } from "@/lib/api/catalog";
import { JssAppPreviewStudio } from "@/components/preview/jss-app-preview-studio";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: `${BRAND.mobileAppName} Mobile App Interactive Preview`,
  description: `Interactive screen preview for the ${BRAND.mobileAppName} Android application.`,
  robots: { index: false, follow: false },
};

export const dynamic = "force-dynamic";

export default async function AppPreviewPage() {
  const [booksRes, categories] = await Promise.all([
    fetchBooks({ size: 12 }),
    fetchPublishedCategories(),
  ]);

  return <JssAppPreviewStudio books={booksRes.items} categories={categories} />;
}
