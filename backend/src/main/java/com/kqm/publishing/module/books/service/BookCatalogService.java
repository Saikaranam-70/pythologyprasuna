package com.kqm.publishing.module.books.service;

import com.kqm.publishing.common.api.PagedResponse;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.AuthorDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.CategoryDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.AuthorMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.CategoryMongoRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BookCatalogService {
    private final BookMongoRepository bookRepo;
    private final AuthorMongoRepository authorRepo;
    private final CategoryMongoRepository categoryRepo;

    public record BookDto(
        String id,
        String slug,
        String title,
        String subtitle,
        List<AuthorDoc> authors,
        List<CategoryDoc> categories,
        String publisher,
        String isbn,
        String language,
        Integer pageCount,
        String publicationDate,
        String synopsis,
        String descriptionHtml,
        List<String> highlights,
        List<String> tags,
        String coverUrl,
        List<String> promoImages,
        long priceMinor,
        Long discountPriceMinor,
        String currency,
        double ratingAvg,
        int reviewCount,
        boolean previewEnabled,
        Integer previewPagesCount,
        boolean isFeatured,
        boolean isBestseller,
        boolean isNewRelease,
        String format,
        String googlePlayProductId,
        Map<String, String> seo
    ) {
        public BookDto(
            String id,
            String slug,
            String title,
            String subtitle,
            List<AuthorDoc> authors,
            List<CategoryDoc> categories,
            String publisher,
            String isbn,
            String language,
            Integer pageCount,
            String publicationDate,
            String synopsis,
            String descriptionHtml,
            List<String> highlights,
            List<String> tags,
            String coverUrl,
            List<String> promoImages,
            long priceMinor,
            Long discountPriceMinor,
            String currency,
            double ratingAvg,
            int reviewCount,
            boolean previewEnabled,
            Integer previewPagesCount,
            boolean isFeatured,
            boolean isBestseller,
            boolean isNewRelease,
            String format,
            Map<String, String> seo
        ) {
            this(
                id, slug, title, subtitle, authors, categories, publisher, isbn, language,
                pageCount, publicationDate, synopsis, descriptionHtml, highlights, tags,
                coverUrl, promoImages, priceMinor, discountPriceMinor, currency,
                ratingAvg, reviewCount, previewEnabled, previewPagesCount,
                isFeatured, isBestseller, isNewRelease, format, null, seo
            );
        }
    }

    public BookCatalogService(
        BookMongoRepository bookRepo,
        AuthorMongoRepository authorRepo,
        CategoryMongoRepository categoryRepo
    ) {
        this.bookRepo = bookRepo;
        this.authorRepo = authorRepo;
        this.categoryRepo = categoryRepo;
    }

    public PagedResponse<BookDto> searchPublished(
        String q,
        String categorySlug,
        String authorSlug,
        Long minPrice,
        Long maxPrice,
        Double minRating,
        String sort,
        Boolean featured,
        Boolean bestseller,
        Boolean newRelease,
        int page,
        int size
    ) {
        String categoryIdFilter = categorySlug == null || categorySlug.isBlank() ? null :
            categoryRepo.findBySlug(categorySlug).map(CategoryDoc::getId).orElse("__none__");
        String authorIdFilter = authorSlug == null || authorSlug.isBlank() ? null :
            authorRepo.findBySlug(authorSlug).map(AuthorDoc::getId).orElse("__none__");

        List<BookDoc> published = bookRepo.findByStatus("PUBLISHED");
        List<BookDoc> filtered = published.stream()
            .filter(b -> q == null || q.isBlank() || matchesQuery(b, q.toLowerCase()))
            .filter(b -> categoryIdFilter == null || b.getCategoryIds().contains(categoryIdFilter))
            .filter(b -> authorIdFilter == null || b.getAuthorIds().contains(authorIdFilter))
            .filter(b -> minPrice == null || effectivePrice(b) >= minPrice)
            .filter(b -> maxPrice == null || effectivePrice(b) <= maxPrice)
            .filter(b -> minRating == null || b.getRatingAvg() >= minRating)
            .filter(b -> featured == null || !featured || b.isFeatured())
            .filter(b -> bestseller == null || !bestseller || b.isBestseller())
            .filter(b -> newRelease == null || !newRelease || b.isNewRelease())
            .sorted(resolveComparator(sort))
            .toList();

        int safeSize = Math.max(1, Math.min(size, 50));
        int safePage = Math.max(1, page);
        int fromIdx = Math.min((safePage - 1) * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());
        List<BookDto> items = filtered.subList(fromIdx, toIdx).stream().map(this::toDto).toList();
        int totalPages = (int) Math.ceil((double) filtered.size() / safeSize);

        return new PagedResponse<>(items, safePage, safeSize, filtered.size(), totalPages);
    }

    public BookDto getPublishedBySlug(String slug) {
        BookDoc doc = bookRepo.findBySlug(slug)
            .filter(b -> "PUBLISHED".equals(b.getStatus()))
            .orElseThrow(() -> AppException.notFound("BOOK_NOT_FOUND", "Published book not found."));
        return toDto(doc);
    }

    public List<Map<String, String>> suggestions(String q) {
        if (q == null || q.trim().length() < 2) return List.of();
        String lower = q.trim().toLowerCase();
        return bookRepo.findByStatus("PUBLISHED").stream()
            .filter(b -> matchesQuery(b, lower))
            .limit(8)
            .map(b -> Map.of("title", b.getTitle(), "slug", b.getSlug()))
            .toList();
    }

    public BookDto toDto(BookDoc b) {
        List<AuthorDoc> authors = b.getAuthorIds().isEmpty() ? List.of() : authorRepo.findAllById(b.getAuthorIds());
        List<CategoryDoc> categories = b.getCategoryIds().isEmpty() ? List.of() : categoryRepo.findAllById(b.getCategoryIds());
        return new BookDto(
            b.getId(), b.getSlug(), b.getTitle(), b.getSubtitle(),
            authors, categories, b.getPublisher(), b.getIsbn(), b.getLanguage(),
            b.getPageCount(), b.getPublicationDate(), b.getSynopsis(), b.getDescriptionHtml(),
            b.getHighlights(), b.getTags(), b.getCoverUrl(), b.getPromoImages(),
            b.getPriceMinor(), b.getDiscountPriceMinor(), b.getCurrency(),
            b.getRatingAvg(), b.getReviewCount(), b.isPreviewEnabled(), b.getPreviewPagesCount(),
            b.isFeatured(), b.isBestseller(), b.isNewRelease(), b.getFormat(),
            resolvePlayProductId(b), b.getSeo()
        );
    }

    public static String resolvePlayProductId(BookDoc b) {
        if (b.getGooglePlayProductId() != null && !b.getGooglePlayProductId().isBlank()) {
            return b.getGooglePlayProductId().trim().toLowerCase();
        }
        String raw = b.getSlug() != null && !b.getSlug().isBlank() ? b.getSlug() : b.getId();
        String sanitized = raw.toLowerCase().replaceAll("[^a-z0-9_.]+", "_").replaceAll("^_+|_+$", "");
        String sku = "kqm_book_" + sanitized;
        return sku.length() > 80 ? sku.substring(0, 80) : sku;
    }

    private long effectivePrice(BookDoc b) {
        return b.getDiscountPriceMinor() != null ? b.getDiscountPriceMinor() : b.getPriceMinor();
    }

    private boolean matchesQuery(BookDoc b, String q) {
        return (b.getTitle() != null && b.getTitle().toLowerCase().contains(q))
            || (b.getSynopsis() != null && b.getSynopsis().toLowerCase().contains(q))
            || (b.getIsbn() != null && b.getIsbn().toLowerCase().contains(q))
            || b.getTags().stream().anyMatch(t -> t.toLowerCase().contains(q));
    }

    private Comparator<BookDoc> resolveComparator(String sort) {
        if (sort == null) return Comparator.comparing(BookDoc::getCreatedAt).reversed();
        return switch (sort) {
            case "price_asc" -> Comparator.comparingLong(this::effectivePrice);
            case "price_desc" -> Comparator.comparingLong(this::effectivePrice).reversed();
            case "rating" -> Comparator.comparingDouble(BookDoc::getRatingAvg).reversed();
            case "bestseller" -> Comparator.comparing(BookDoc::isBestseller).reversed();
            default -> Comparator.comparing(BookDoc::getCreatedAt).reversed();
        };
    }
}
