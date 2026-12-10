export interface BookAuthor {
  id: string;
  slug: string;
  name: string;
  qualifications?: string;
  designation?: string;
  experienceYears?: number;
  bio?: string;
  portraitUrl?: string;
}

export interface BookCategory {
  id: string;
  slug: string;
  name: string;
  description?: string;
  seoDescription?: string;
  bannerUrl?: string;
  publishedBookCount: number;
  displayOrder: number;
}

export interface Book {
  id: string;
  slug: string;
  title: string;
  subtitle?: string;
  authors: BookAuthor[];
  categories: BookCategory[];
  publisher: string;
  isbn?: string;
  language: string;
  pageCount?: number;
  publicationDate?: string;
  synopsis: string;
  descriptionHtml?: string;
  highlights: string[];
  tags: string[];
  coverUrl?: string;
  promoImages?: string[];
  priceMinor: number;
  discountPriceMinor?: number | null;
  currency: string;
  ratingAvg: number;
  reviewCount: number;
  previewEnabled: boolean;
  previewPagesCount?: number;
  isFeatured: boolean;
  isBestseller: boolean;
  isNewRelease?: boolean;
  format?: "EPUB" | "PDF";
  seo?: {
    metaTitle?: string;
    metaDescription?: string;
  };
}

export interface BookCollection {
  id: string;
  slug: string;
  title: string;
  description: string;
  books: Book[];
}

export interface VerifiedReview {
  id: string;
  bookId: string;
  bookTitle?: string;
  bookSlug?: string;
  reviewerName: string;
  rating: number;
  title: string;
  body: string;
  verifiedPurchase: boolean;
  createdAt: string;
}

export interface FaqItem {
  id: string;
  question: string;
  answer: string;
  category: string;
}

export interface PublicCmsPayload {
  heroHeading?: string;
  heroSubheading?: string;
  aboutPhilosophy?: string;
  announcements?: string[];
  faqs?: FaqItem[];
}

export interface PaginatedResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface CartItem {
  bookId: string;
  slug: string;
  title: string;
  authorName: string;
  coverUrl?: string;
  priceMinor: number;
  discountPriceMinor?: number | null;
  currency: string;
}
