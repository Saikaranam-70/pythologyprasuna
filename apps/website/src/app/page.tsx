import type { Metadata } from "next";
import Link from "next/link";
import Image from "next/image";
import {
  ArrowRight,
  Award,
  BookOpen,
  CheckCircle2,
  GraduationCap,
  Lock,
  Star,
} from "lucide-react";
import { HeroSection } from "@/components/home/hero-section";
import { FeaturedBooks } from "@/components/home/featured-books";
import { JssAppPromo } from "@/components/home/jss-app-promo";
import { NewsletterForm } from "@/components/home/newsletter-form";
import { BookCard } from "@/components/catalog/book-card";
import { CategoryCard } from "@/components/catalog/category-card";
import { SectionHeading } from "@/components/ui/section-heading";
import { HorizontalShelf } from "@/components/ui/horizontal-shelf";
import { Reveal } from "@/components/ui/reveal";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import {
  fetchApprovedReviews,
  fetchBooks,
  fetchFeaturedCollections,
  fetchPublicCms,
  fetchPublishedCategories,
} from "@/lib/api/catalog";
import { BRAND } from "@/lib/brand";

export const metadata: Metadata = {
  title: {
    absolute: `${BRAND.shortName} | Pathology & Medical Books by ${BRAND.doctor.name}`,
  },
  description:
    "Official digital publishing platform of Dr. Siva Kumar (MBBS, MD Pathology, Professor of Pathology, 14 Years Teaching Experience). Buy pathology manuals and medical books on pathologyprasuna.com and read in the JSS app.",
  alternates: { canonical: "/" },
};

export const revalidate = 15;

export default async function HomePage() {
  const [
    featuredRes,
    bestsellerRes,
    newReleasesRes,
    allBooksRes,
    categories,
    collections,
    reviews,
    cms,
  ] = await Promise.all([
    fetchBooks({ featured: true, size: 10 }),
    fetchBooks({ bestseller: true, size: 10 }),
    fetchBooks({ newRelease: true, sort: "newest", size: 10 }),
    fetchBooks({ size: 12 }),
    fetchPublishedCategories(),
    fetchFeaturedCollections(),
    fetchApprovedReviews(),
    fetchPublicCms(),
  ]);

  const featuredBooks =
    featuredRes.items.length > 0 ? featuredRes.items : allBooksRes.items;
  const heroBooks = allBooksRes.items.length > 0 ? allBooksRes.items : featuredBooks;
  const bestsellingBooks = bestsellerRes.items;
  const newReleases = newReleasesRes.items;
  const recommendedBooks = featuredBooks.length > 0 ? featuredBooks : newReleases;

  const catalogItemListJsonLd =
    heroBooks.length > 0
      ? {
          "@context": "https://schema.org",
          "@type": "ItemList",
          name: `${BRAND.shortName} Catalog`,
          itemListElement: heroBooks.slice(0, 10).map((book, idx) => ({
            "@type": "ListItem",
            position: idx + 1,
            url: `${BRAND.siteUrl}/books/${book.slug}`,
            name: book.title,
          })),
        }
      : null;

  return (
    <div>
      {catalogItemListJsonLd && (
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(catalogItemListJsonLd) }}
        />
      )}
      {/* 1. Editorial Hero Showcase */}
      <HeroSection
        heading={cms.heroHeading || "Explore Knowledge. Expand Understanding."}
        subheading={
          cms.heroSubheading ||
          "Discover educational books and learning resources from Knowledge of Quantum Medicine."
        }
        featuredBooks={heroBooks}
      />

      {/* 2. Featured / Published Books Carousel Section */}
      <FeaturedBooks books={featuredBooks} />

      {/* 3. Dr. Siva Kumar Editorial Introduction */}
      <section className="border-y border-line bg-subtle/55 py-10 sm:py-12">
        <Reveal className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid items-center gap-8 lg:grid-cols-12 rounded-2xl border border-gold/30 bg-surface p-6 sm:p-8 lg:p-10 shadow-card">
            <div className="lg:col-span-4">
              <div className="relative mx-auto aspect-[5/6] max-w-[17rem] overflow-hidden rounded-2xl border-2 border-gold/45 bg-[#E8EEF5] shadow-book">
                <Image
                  src={BRAND.doctor.portrait}
                  alt={BRAND.doctor.portraitAlt}
                  fill
                  sizes="(max-width: 1024px) 100vw, 320px"
                  className="object-cover object-top"
                />
              </div>
            </div>

            <div className="lg:col-span-8 space-y-4">
              <Badge variant="crimsonSoft">Founder &amp; Academic Author</Badge>
              <h2 className="font-serif text-2xl sm:text-3xl font-bold text-ink leading-tight">
                Knowledge Guided by Experience.
              </h2>

              <div className="space-y-0.5 border-l-[3px] border-gold pl-4">
                <p className="font-serif text-xl font-bold text-ink">
                  {BRAND.doctor.name}
                </p>
                <p className="text-sm font-semibold text-crimson">
                  {BRAND.doctor.qualifications}
                </p>
                <p className="text-xs sm:text-sm font-medium text-ink-muted">
                  {BRAND.doctor.designation} &bull; {BRAND.doctor.teachingExperience}
                </p>
              </div>

              <p className="font-reading text-base leading-relaxed text-ink-secondary">
                {cms.aboutPhilosophy ||
                  `With ${BRAND.doctor.teachingExperience.toLowerCase()} as a ${BRAND.doctor.designation}, ${BRAND.doctor.name} founded ${BRAND.shortName} to bring clarity, academic rigor, and structured digital medical education to students and lifelong learners.`}
              </p>

              <div className="grid gap-3 sm:grid-cols-2 pt-1">
                <div className="flex items-center gap-2.5 rounded-xl border border-line bg-canvas px-4 py-2.5 text-xs sm:text-sm font-medium text-ink">
                  <GraduationCap className="h-4 w-4 text-crimson shrink-0" />
                  <span>{BRAND.doctor.qualifications}</span>
                </div>
                <div className="flex items-center gap-2.5 rounded-xl border border-line bg-canvas px-4 py-2.5 text-xs sm:text-sm font-medium text-ink">
                  <Award className="h-4 w-4 text-gold shrink-0" />
                  <span>{BRAND.doctor.teachingExperience}</span>
                </div>
              </div>

              <div className="pt-1">
                <Link href="/about">
                  <Button variant="navy" size="md">
                    About {BRAND.doctor.name} <ArrowRight className="h-4 w-4" />
                  </Button>
                </Link>
              </div>
            </div>
          </div>
        </Reveal>
      </section>

      {/* 4. Explore Categories (Horizontal scrolling shelf) */}
      {categories.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-6">
          <SectionHeading
            eyebrow="Academic Disciplines"
            title="Explore Categories"
            ctaLabel="All Categories"
            ctaHref="/categories"
            tone="royal"
          />
          <Reveal>
            <HorizontalShelf itemCount={categories.length} label="categories">
              {categories.map((cat) => (
                <div
                  key={cat.id}
                  className="w-[74%] sm:w-[46%] md:w-[31%] lg:w-[23.5%] shrink-0 snap-start flex"
                >
                  <CategoryCard category={cat} />
                </div>
              ))}
            </HorizontalShelf>
          </Reveal>
        </section>
      )}

      {/* 5. Bestselling Books (Horizontal scrolling shelf) */}
      {bestsellingBooks.length > 0 && (
        <section className="border-t border-line bg-subtle/40 py-10">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 space-y-6">
            <SectionHeading
              eyebrow="Reader Favorites"
              title="Bestselling Books"
              ctaLabel="Explore Bestsellers"
              ctaHref="/bestsellers"
              tone="gold"
            />
            <Reveal>
              <HorizontalShelf itemCount={bestsellingBooks.length} label="bestselling books">
                {bestsellingBooks.map((book) => (
                  <div
                    key={book.id}
                    className="w-[74%] sm:w-[46%] md:w-[31%] lg:w-[23.5%] shrink-0 snap-start"
                  >
                    <BookCard book={book} />
                  </div>
                ))}
              </HorizontalShelf>
            </Reveal>
          </div>
        </section>
      )}

      {/* 6. New Releases (Horizontal scrolling shelf) */}
      {newReleases.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-6">
          <SectionHeading
            eyebrow="Latest Editions"
            title="New Releases"
            ctaLabel="All New Releases"
            ctaHref="/new-releases"
            tone="crimson"
          />
          <Reveal>
            <HorizontalShelf itemCount={newReleases.length} label="new releases">
              {newReleases.map((book) => (
                <div
                  key={book.id}
                  className="w-[74%] sm:w-[46%] md:w-[31%] lg:w-[23.5%] shrink-0 snap-start"
                >
                  <BookCard book={book} />
                </div>
              ))}
            </HorizontalShelf>
          </Reveal>
        </section>
      )}

      {/* 7. Collections & Complete Catalog Shelf */}
      {collections.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8 space-y-8">
          {collections.map((collection) => (
            <div key={collection.id} className="space-y-5">
              <SectionHeading
                eyebrow="Featured Collection"
                title={collection.title}
                subtitle={collection.description}
                tone="royal"
              />
              <HorizontalShelf itemCount={collection.books.length} label={collection.title}>
                {collection.books.map((book) => (
                  <div
                    key={book.id}
                    className="w-[74%] sm:w-[46%] md:w-[31%] lg:w-[23.5%] shrink-0 snap-start"
                  >
                    <BookCard book={book} />
                  </div>
                ))}
              </HorizontalShelf>
            </div>
          ))}
        </section>
      )}

      {recommendedBooks.length > 0 && (
        <section className="border-t border-line bg-canvas py-10">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 space-y-6">
            <SectionHeading
              eyebrow="Editor Selection"
              title="Recommended Books"
              ctaLabel="Full Catalog"
              ctaHref="/books"
              tone="gold"
            />
            <Reveal>
              <HorizontalShelf itemCount={recommendedBooks.length} label="recommended books">
                {recommendedBooks.map((book) => (
                  <div
                    key={book.id}
                    className="w-[74%] sm:w-[46%] md:w-[31%] lg:w-[23.5%] shrink-0 snap-start"
                  >
                    <BookCard book={book} />
                  </div>
                ))}
              </HorizontalShelf>
            </Reveal>
          </div>
        </section>
      )}

      {/* 8. Why Choose Knowledge of Quantum Medicine */}
      <section className="border-y border-line bg-subtle/60 py-10 sm:py-12">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 space-y-8">
          <SectionHeading
            eyebrow="Academic Integrity"
            title={`Why Choose ${BRAND.shortName}?`}
            align="center"
            tone="crimson"
          />

          <Reveal className="grid gap-5 md:grid-cols-3">
            <Card className="p-6 hover:border-gold/55 transition-colors">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-crimson/20 bg-crimson/10 text-crimson">
                <GraduationCap className="h-5 w-5" />
              </div>
              <h3 className="mt-4 font-serif text-lg font-bold text-ink">
                Professor-Led Clarity
              </h3>
              <p className="mt-2 text-sm leading-relaxed text-ink-muted">
                Authored and guided by {BRAND.doctor.name} ({BRAND.doctor.qualifications}), bringing {BRAND.doctor.teachingExperience.toLowerCase()} directly into structured educational editions.
              </p>
            </Card>

            <Card className="p-6 hover:border-gold/55 transition-colors">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-royal/20 bg-royal/10 text-royal">
                <BookOpen className="h-5 w-5" />
              </div>
              <h3 className="mt-4 font-serif text-lg font-bold text-ink">
                Built for Long Study Sessions
              </h3>
              <p className="mt-2 text-sm leading-relaxed text-ink-muted">
                Comfortable typography, Day/Sepia/Night reading modes, bookmarks, notes, and cross-session progress inside the dedicated {BRAND.mobileAppName} mobile reader.
              </p>
            </Card>

            <Card className="p-6 hover:border-gold/55 transition-colors">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-gold/30 bg-gold/15 text-gold">
                <Lock className="h-5 w-5" />
              </div>
              <h3 className="mt-4 font-serif text-lg font-bold text-ink">
                Verified &amp; Protected Access
              </h3>
              <p className="mt-2 text-sm leading-relaxed text-ink-muted">
                Protected account access, genuine reader reviews, and single-device licensing managed cleanly through the {BRAND.mobileAppName} app.
              </p>
            </Card>
          </Reveal>
        </div>
      </section>

      {/* 9. Genuine Reader Reviews */}
      {reviews.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-6">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
            <SectionHeading
              eyebrow="Authentic Feedback"
              title="Genuine Reader Reviews"
              tone="gold"
            />
            <Badge variant="success" className="self-start sm:self-auto">
              <CheckCircle2 className="h-3.5 w-3.5" />
              Verified Purchases Only
            </Badge>
          </div>

          <Reveal>
            <HorizontalShelf itemCount={reviews.length} label="reader reviews">
              {reviews.map((rev) => (
                <Card
                  key={rev.id}
                  className="w-[82%] sm:w-[48%] lg:w-[32%] shrink-0 snap-start p-5 flex flex-col justify-between gap-3 border-line hover:border-gold/50"
                >
                  <div className="space-y-2.5">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-1">
                        {Array.from({ length: 5 }).map((_, i) => (
                          <Star
                            key={i}
                            className={`h-4 w-4 ${i < rev.rating ? "fill-gold text-gold" : "text-line-strong"
                              }`}
                          />
                        ))}
                      </div>
                      {rev.verifiedPurchase && (
                        <Badge variant="success">Verified Buyer</Badge>
                      )}
                    </div>
                    {rev.bookTitle && (
                      <Link
                        href={rev.bookSlug ? `/books/${encodeURIComponent(rev.bookSlug)}` : "/books"}
                        className="inline-block text-[11px] font-bold uppercase tracking-wider text-crimson hover:underline line-clamp-1"
                      >
                        {rev.bookTitle}
                      </Link>
                    )}
                    <h3 className="font-serif text-base font-bold text-ink line-clamp-1">
                      {rev.title}
                    </h3>
                    <p className="font-reading text-sm leading-relaxed text-ink-secondary line-clamp-3">
                      {rev.body}
                    </p>
                  </div>
                  <p className="pt-2 border-t border-line text-xs font-medium text-ink-muted">
                    &mdash; {rev.reviewerName}
                  </p>
                </Card>
              ))}
            </HorizontalShelf>
          </Reveal>
        </section>
      )}

      {/* 10. JSS Mobile App Promotion + Newsletter (Compact side-by-side rhythm) */}
      <section id="jss-app" className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8 space-y-8">
        <Reveal>
          <JssAppPromo />
        </Reveal>
        <Reveal>
          <NewsletterForm />
        </Reveal>
      </section>
    </div>
  );
}
