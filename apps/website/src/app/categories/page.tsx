import type { Metadata } from "next";
import Link from "next/link";
import { fetchPublishedCategories } from "@/lib/api/catalog";
import { CategoryCard } from "@/components/catalog/category-card";
import { JssAppPromo } from "@/components/home/jss-app-promo";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { Reveal } from "@/components/ui/reveal";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { BRAND, SUGGESTED_SUBJECT_AREAS } from "@/lib/brand";

export const metadata: Metadata = {
  title: "Subject Categories",
  description: `Explore Pathology, Clinical Education, Reference Books, and Medical Education categories published by ${BRAND.shortName}.`,
  alternates: { canonical: "/categories" },
  openGraph: {
    title: `Categories | ${BRAND.shortName}`,
    description: `Browse subject collections curated by ${BRAND.doctor.name}.`,
    url: `${BRAND.siteUrl}/categories`,
  },
};

export const revalidate = 15;

export default async function CategoriesPage() {
  const categories = await fetchPublishedCategories();

  return (
    <div>
      {/* Academic Header Band */}
      <section className="border-b border-line bg-subtle/70">
        <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-12 lg:px-8 space-y-4">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: "Categories" },
            ]}
          />
          <div className="space-y-2">
            <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-crimson">
              Academic Classification
            </span>
            <h1 className="font-serif text-3xl sm:text-4xl lg:text-[2.6rem] font-bold text-ink tracking-tight">
              Browse Categories
            </h1>
            <p className="max-w-2xl text-sm sm:text-base leading-relaxed text-ink-muted">
              Disciplines appear publicly as soon as verified digital editions are published and assigned by {BRAND.shortName}.
            </p>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8 space-y-14">
        {categories.length > 0 ? (
          <Reveal className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {categories.map((cat) => (
              <CategoryCard key={cat.id} category={cat} />
            ))}
          </Reveal>
        ) : (
          <Card className="p-8 sm:p-10 space-y-6 border-gold/30">
            <div className="space-y-2">
              <Badge variant="gold">Publishing Policy</Badge>
              <h2 className="font-serif text-2xl font-bold text-ink">
                Active Categories Populate Upon Title Release
              </h2>
              <p className="text-sm sm:text-base text-ink-secondary max-w-2xl">
                To ensure genuine academic browsing without empty shelves, only categories with published titles appear here. Configured focus disciplines include:
              </p>
            </div>
            <div className="flex flex-wrap gap-2">
              {SUGGESTED_SUBJECT_AREAS.map((area) => (
                <Badge key={area} variant="default" className="px-4 py-1.5 text-xs">
                  {area}
                </Badge>
              ))}
            </div>
            <div className="pt-2">
              <Link href="/books">
                <Button variant="primary" size="sm">
                  Explore All Books
                </Button>
              </Link>
            </div>
          </Card>
        )}

        <Reveal>
          <JssAppPromo />
        </Reveal>
      </div>
    </div>
  );
}
