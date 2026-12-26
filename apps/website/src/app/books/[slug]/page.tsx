import type { Metadata } from "next";
import { notFound } from "next/navigation";
import Link from "next/link";
import {
  BookOpen,
  Calendar,
  CheckCircle2,
  FileText,
  Globe,
  Hash,
  ShieldCheck,
  Smartphone,
  Star,
} from "lucide-react";
import { fetchApprovedReviews, fetchBookBySlug, fetchBooks } from "@/lib/api/catalog";
import { BookDetailActions } from "@/components/catalog/book-detail-actions";
import { BookCoverVisual } from "@/components/catalog/book-cover-visual";
import { BookCard } from "@/components/catalog/book-card";
import { JssAppPromo } from "@/components/home/jss-app-promo";
import { Breadcrumbs } from "@/components/ui/breadcrumbs";
import { SectionHeading } from "@/components/ui/section-heading";
import { HorizontalShelf } from "@/components/ui/horizontal-shelf";
import { Reveal } from "@/components/ui/reveal";
import { Badge } from "@/components/ui/badge";
import { Card } from "@/components/ui/card";
import { BRAND } from "@/lib/brand";
import { computeDiscountPercent, formatPriceMinor } from "@/lib/utils";

export const revalidate = 15;

interface BookDetailPageProps {
  params: Promise<{ slug: string }>;
}

export async function generateMetadata({ params }: BookDetailPageProps): Promise<Metadata> {
  const { slug } = await params;
  const book = await fetchBookBySlug(slug);
  if (!book) {
    return { title: "Book Not Found" };
  }
  const authorNames = book.authors.map((a) => a.name).join(", ") || BRAND.doctor.name;
  const metaTitle = book.seo?.metaTitle || `${book.title} — ${authorNames}`;
  const metaDesc = book.seo?.metaDescription || book.synopsis;
  const coverImage = book.coverUrl || BRAND.logo.primary;

  return {
    title: metaTitle,
    description: metaDesc,
    keywords: [
      book.title,
      authorNames,
      ...book.categories.map((c) => c.name),
      ...(book.tags || []),
      ...(book.isbn ? [book.isbn] : []),
      BRAND.shortName,
      BRAND.domain,
    ],
    authors: [{ name: authorNames }],
    alternates: { canonical: `/books/${book.slug}` },
    openGraph: {
      type: "book",
      title: metaTitle,
      description: metaDesc,
      url: `${BRAND.siteUrl}/books/${book.slug}`,
      isbn: book.isbn,
      authors: [authorNames],
      images: [{ url: coverImage, alt: book.title }],
    },
    twitter: {
      card: "summary_large_image",
      title: metaTitle,
      description: metaDesc,
      images: [coverImage],
    },
  };
}

export default async function BookDetailPage({ params }: BookDetailPageProps) {
  const { slug } = await params;
  const book = await fetchBookBySlug(slug);

  if (!book) {
    notFound();
  }

  const [reviews, relatedRes] = await Promise.all([
    fetchApprovedReviews(book.id),
    fetchBooks({
      category: book.categories[0]?.slug,
      size: 5,
    }),
  ]);

  const relatedBooks = relatedRes.items.filter((b) => b.id !== book.id).slice(0, 4);
  const discountPct = computeDiscountPercent(book.priceMinor, book.discountPriceMinor);
  const effectivePrice = book.discountPriceMinor ?? book.priceMinor;
  const authorNames = book.authors.map((a) => a.name).join(", ") || BRAND.doctor.name;

  const bookUrl = `${BRAND.siteUrl}/books/${book.slug}`;
  const bookImage = book.coverUrl || `${BRAND.siteUrl}${BRAND.logo.primary}`;

  const bookJsonLd = {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": "Book",
        "@id": `${bookUrl}#book`,
        name: book.title,
        url: bookUrl,
        image: bookImage,
        description: book.synopsis,
        bookFormat: "https://schema.org/EBook",
        author: {
          "@type": "Person",
          name: authorNames,
        },
        publisher: {
          "@type": "Organization",
          name: book.publisher || BRAND.shortName,
          url: BRAND.siteUrl,
        },
        isbn: book.isbn,
        inLanguage: book.language || "English",
        numberOfPages: book.pageCount,
        datePublished: book.publicationDate,
        offers: {
          "@type": "Offer",
          url: bookUrl,
          price: (effectivePrice / 100).toFixed(2),
          priceCurrency: book.currency || "INR",
          availability: "https://schema.org/InStock",
          seller: {
            "@type": "Organization",
            name: BRAND.shortName,
          },
        },
        ...(book.reviewCount > 0 && {
          aggregateRating: {
            "@type": "AggregateRating",
            ratingValue: book.ratingAvg.toFixed(1),
            reviewCount: book.reviewCount,
            bestRating: "5",
            worstRating: "1",
          },
        }),
        ...(reviews.length > 0 && {
          review: reviews.slice(0, 5).map((r) => ({
            "@type": "Review",
            author: { "@type": "Person", name: r.reviewerName || "Verified Reader" },
            reviewRating: {
              "@type": "Rating",
              ratingValue: String(r.rating),
              bestRating: "5",
              worstRating: "1",
            },
            name: r.title,
            reviewBody: r.body,
          })),
        }),
      },
      {
        "@type": "BreadcrumbList",
        itemListElement: [
          { "@type": "ListItem", position: 1, name: "Home", item: BRAND.siteUrl },
          { "@type": "ListItem", position: 2, name: "Explore Books", item: `${BRAND.siteUrl}/books` },
          ...(book.categories[0]
            ? [
                {
                  "@type": "ListItem",
                  position: 3,
                  name: book.categories[0].name,
                  item: `${BRAND.siteUrl}/books?category=${encodeURIComponent(book.categories[0].slug)}`,
                },
                { "@type": "ListItem", position: 4, name: book.title, item: bookUrl },
              ]
            : [{ "@type": "ListItem", position: 3, name: book.title, item: bookUrl }]),
        ],
      },
    ],
  };

  return (
    <div>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(bookJsonLd) }}
      />

      {/* Top Breadcrumb Bar */}
      <div className="border-b border-line bg-subtle/60">
        <div className="mx-auto max-w-7xl px-4 py-3.5 sm:px-6 lg:px-8">
          <Breadcrumbs
            items={[
              { label: "Home", href: "/" },
              { label: "Explore Books", href: "/books" },
              ...(book.categories[0]
                ? [
                    {
                      label: book.categories[0].name,
                      href: `/books?category=${encodeURIComponent(book.categories[0].slug)}`,
                    },
                  ]
                : []),
              { label: book.title },
            ]}
          />
        </div>
      </div>

      <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-12 lg:px-8 space-y-16">
        {/* Two-Column Publication Showcase */}
        <section className="grid gap-10 lg:grid-cols-12 items-start">
          {/* Left Column: Framed Hardcover Cover + Metadata Card */}
          <div className="lg:col-span-5 lg:sticky lg:top-28 space-y-5">
            <div className="rounded-3xl border border-gold/35 bg-gradient-to-b from-subtle/90 to-subtle/40 p-8 sm:p-10 flex flex-col items-center justify-center shadow-card">
              <div className="w-56 sm:w-64">
                <BookCoverVisual
                  title={book.title}
                  author={authorNames}
                  format={book.format || "PDF"}
                  coverUrl={book.coverUrl}
                  badgeLabel={book.isBestseller ? "Bestseller" : "JSS Edition"}
                  size="lg"
                  priority
                  className="w-full"
                />
              </div>
              <div
                aria-hidden="true"
                className="mt-2 h-4 w-56 sm:w-64 rounded-[100%] bg-navy/15 blur-sm"
              />
            </div>

            {/* Compact Bibliographic Card */}
            <Card className="p-5 grid grid-cols-2 gap-4 text-xs border-line">
              <div className="flex items-start gap-2.5">
                <Hash className="h-4 w-4 text-gold shrink-0 mt-0.5" />
                <div>
                  <span className="text-ink-muted block">ISBN</span>
                  <span className="font-semibold text-ink">
                    {book.isbn || "Assigned at release"}
                  </span>
                </div>
              </div>
              <div className="flex items-start gap-2.5">
                <Globe className="h-4 w-4 text-gold shrink-0 mt-0.5" />
                <div>
                  <span className="text-ink-muted block">Language</span>
                  <span className="font-semibold text-ink">{book.language || "English"}</span>
                </div>
              </div>
              <div className="flex items-start gap-2.5">
                <FileText className="h-4 w-4 text-crimson shrink-0 mt-0.5" />
                <div>
                  <span className="text-ink-muted block">Format &amp; Pages</span>
                  <span className="font-semibold text-ink">
                    Digital Book{" "}
                    {book.pageCount ? `• ${book.pageCount} pages` : ""}
                  </span>
                </div>
              </div>
              <div className="flex items-start gap-2.5">
                <Calendar className="h-4 w-4 text-royal shrink-0 mt-0.5" />
                <div>
                  <span className="text-ink-muted block">Published</span>
                  <span className="font-semibold text-ink">
                    {book.publicationDate || "Current Edition"}
                  </span>
                </div>
              </div>
            </Card>
          </div>

          {/* Right Column: Editorial Details, Navy Acquisition Box, Synopsis & Highlights */}
          <div className="lg:col-span-7 space-y-6">
            <div className="flex flex-wrap gap-2">
              {book.categories.map((cat) => (
                <Link key={cat.id} href={`/books?category=${encodeURIComponent(cat.slug)}`}>
                  <Badge variant="royal">{cat.name}</Badge>
                </Link>
              ))}
              {book.isBestseller && <Badge variant="gold">Bestseller</Badge>}
              {book.isNewRelease && <Badge variant="navy">New Release</Badge>}
              {discountPct > 0 && <Badge variant="crimson">Save {discountPct}%</Badge>}
            </div>

            <div>
              <h1 className="font-serif text-3xl sm:text-4xl lg:text-[2.65rem] font-bold text-ink leading-[1.14]">
                {book.title}
              </h1>
              {book.subtitle && (
                <p className="mt-2.5 font-reading text-lg text-ink-secondary">
                  {book.subtitle}
                </p>
              )}
              <p className="mt-3 text-sm font-medium text-ink-secondary">
                By{" "}
                <Link href="/about" className="font-bold text-crimson hover:underline">
                  {authorNames}
                </Link>{" "}
                &bull; Published by{" "}
                <strong className="text-ink">{book.publisher || BRAND.shortName}</strong>
              </p>
            </div>

            {book.reviewCount > 0 && (
              <div className="inline-flex items-center gap-2 rounded-full border border-gold/35 bg-surface px-3.5 py-1.5 text-sm">
                <Star className="h-4 w-4 fill-gold text-gold" />
                <span className="font-bold text-ink">{book.ratingAvg.toFixed(1)}</span>
                <span className="text-ink-muted">({book.reviewCount} verified reviews)</span>
              </div>
            )}

            {/* Deep Navy Acquisition & Pricing Panel */}
            <div className="rounded-2xl border border-gold/45 bg-navy p-5 sm:p-6 text-white space-y-5 shadow-card">
              <div className="flex flex-wrap items-baseline justify-between gap-3 border-b border-white/12 pb-4">
                <div className="flex items-baseline gap-3">
                  <span className="font-serif text-3xl sm:text-4xl font-bold text-white">
                    {formatPriceMinor(effectivePrice, book.currency || "INR")}
                  </span>
                  {book.discountPriceMinor && book.discountPriceMinor < book.priceMinor && (
                    <span className="text-base text-white/50 line-through">
                      {formatPriceMinor(book.priceMinor, book.currency || "INR")}
                    </span>
                  )}
                </div>
                <span className="inline-flex items-center gap-1.5 rounded-full border border-gold/40 bg-gold/10 px-3 py-1 text-xs font-semibold text-gold-soft">
                  <BookOpen className="h-3.5 w-3.5" />
                  Digital Edition
                </span>
              </div>

              <BookDetailActions book={book} />

              <div className="flex flex-wrap gap-5 pt-1 text-xs text-white/75">
                <span className="inline-flex items-center gap-1.5">
                  <Smartphone className="h-3.5 w-3.5 text-gold-soft" />
                  Purchase &amp; read directly in {BRAND.mobileAppName}
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <ShieldCheck className="h-3.5 w-3.5 text-gold-soft" />
                  Protected Single-Device License
                </span>
              </div>
            </div>

            {/* Synopsis */}
            <Card className="p-6 sm:p-7 space-y-3 border-line">
              <h2 className="font-serif text-xl font-bold text-ink">Synopsis</h2>
              <p className="font-reading text-base sm:text-lg leading-relaxed text-ink-secondary">
                {book.synopsis}
              </p>
            </Card>

            {/* Key Highlights */}
            {book.highlights.length > 0 && (
              <Card className="p-6 sm:p-7 space-y-4 border-gold/30 bg-subtle/40">
                <h2 className="font-serif text-xl font-bold text-ink">
                  Learning Highlights &amp; Coverage
                </h2>
                <ul className="space-y-2.5">
                  {book.highlights.map((item, idx) => (
                    <li
                      key={idx}
                      className="flex items-start gap-2.5 text-sm leading-relaxed text-ink-secondary"
                    >
                      <CheckCircle2 className="h-4 w-4 text-success shrink-0 mt-0.5" />
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </Card>
            )}
          </div>
        </section>

        {/* Detailed Description */}
        {book.descriptionHtml && (
          <Reveal>
            <Card className="p-6 sm:p-10 space-y-4 border-line">
              <SectionHeading
                eyebrow="Editorial Overview"
                title="Detailed Description"
                tone="crimson"
              />
              <div className="font-reading text-base sm:text-lg leading-relaxed text-ink-secondary whitespace-pre-line">
                {book.descriptionHtml}
              </div>
            </Card>
          </Reveal>
        )}

        {/* Verified Reviews */}
        <section className="space-y-6">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <SectionHeading
              eyebrow="Reader Feedback"
              title="Reader Reviews & Ratings"
              tone="gold"
            />
            {book.reviewCount > 0 && (
              <div className="inline-flex items-center gap-2 rounded-full border border-gold/35 bg-surface px-4 py-1.5 text-sm shadow-xs">
                <Star className="h-4 w-4 fill-gold text-gold" />
                <span className="font-bold text-ink">{book.ratingAvg.toFixed(1)} / 5</span>
                <span className="text-ink-muted">({book.reviewCount} {book.reviewCount === 1 ? "review" : "reviews"})</span>
              </div>
            )}
          </div>
          {reviews.length > 0 ? (
            <div className="grid gap-5 md:grid-cols-2">
              {reviews.map((rev) => (
                <Card key={rev.id} className="p-6 space-y-3 border-line">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-1">
                      {Array.from({ length: 5 }).map((_, i) => (
                        <Star
                          key={i}
                          className={`h-4 w-4 ${
                            i < rev.rating ? "fill-gold text-gold" : "text-line-strong"
                          }`}
                        />
                      ))}
                    </div>
                    <Badge variant={rev.verifiedPurchase ? "success" : "default"}>
                      {rev.verifiedPurchase ? "Verified Buyer" : "JSS Reader"}
                    </Badge>
                  </div>
                  <h3 className="font-serif text-lg font-bold text-ink">{rev.title}</h3>
                  <p className="font-reading text-sm leading-relaxed text-ink-secondary">
                    {rev.body}
                  </p>
                  <p className="pt-2 border-t border-line text-xs font-medium text-ink-muted">
                    &mdash; {rev.reviewerName}
                  </p>
                </Card>
              ))}
            </div>
          ) : (
            <Card className="p-7 text-sm text-ink-muted border-gold/25">
              No reader reviews have been submitted for this title yet. Readers can submit a rating and review directly in the {BRAND.mobileAppName} mobile app.
            </Card>
          )}
        </section>

        {/* Related Titles (Horizontal scrolling shelf) */}
        {relatedBooks.length > 0 && (
          <section className="space-y-6">
            <SectionHeading
              eyebrow="Continue Exploring"
              title="Related Titles"
              ctaLabel="Browse All Books"
              ctaHref="/books"
              tone="royal"
            />
            <HorizontalShelf itemCount={relatedBooks.length} label="related titles">
              {relatedBooks.map((item) => (
                <div
                  key={item.id}
                  className="w-[74%] sm:w-[46%] md:w-[31%] lg:w-[23.5%] shrink-0 snap-start"
                >
                  <BookCard book={item} />
                </div>
              ))}
            </HorizontalShelf>
          </section>
        )}

        {/* JSS Companion App Reminder */}
        <Reveal>
          <JssAppPromo />
        </Reveal>
      </div>
    </div>
  );
}
