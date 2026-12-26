package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Document(collection = "books")
public class BookDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed(unique = true)
    private String slug;
    private String title;
    private String subtitle;
    private List<String> authorIds = List.of();
    private List<String> categoryIds = List.of();
    private String publisher = "Knowledge of Quantum Medicine";
    private String isbn;
    private String language = "English";
    private Integer pageCount;
    private String publicationDate;
    private String synopsis;
    private String descriptionHtml;
    private List<String> highlights = List.of();
    private List<String> tags = List.of();
    private long priceMinor;
    private Long discountPriceMinor;
    private String currency = "INR";
    private String status = "DRAFT"; // DRAFT, SCHEDULED, PUBLISHED, ARCHIVED
    private Instant scheduledPublishAt;
    private boolean previewEnabled;
    private Integer previewPagesCount;
    private boolean featured;
    private boolean bestseller;
    private boolean newRelease;
    private String format = "EPUB";
    private String googlePlayProductId;
    private String coverUrl;
    private List<String> promoImages = List.of();
    private double ratingAvg;
    private int reviewCount;
    private String activeContentVersionId;
    private Map<String, String> seo = Map.of();
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }
    public List<String> getAuthorIds() { return authorIds; }
    public void setAuthorIds(List<String> authorIds) { this.authorIds = authorIds; }
    public List<String> getCategoryIds() { return categoryIds; }
    public void setCategoryIds(List<String> categoryIds) { this.categoryIds = categoryIds; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public Integer getPageCount() { return pageCount; }
    public void setPageCount(Integer pageCount) { this.pageCount = pageCount; }
    public String getPublicationDate() { return publicationDate; }
    public void setPublicationDate(String publicationDate) { this.publicationDate = publicationDate; }
    public String getSynopsis() { return synopsis; }
    public void setSynopsis(String synopsis) { this.synopsis = synopsis; }
    public String getDescriptionHtml() { return descriptionHtml; }
    public void setDescriptionHtml(String descriptionHtml) { this.descriptionHtml = descriptionHtml; }
    public List<String> getHighlights() { return highlights; }
    public void setHighlights(List<String> highlights) { this.highlights = highlights; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
    public long getPriceMinor() { return priceMinor; }
    public void setPriceMinor(long priceMinor) { this.priceMinor = priceMinor; }
    public Long getDiscountPriceMinor() { return discountPriceMinor; }
    public void setDiscountPriceMinor(Long discountPriceMinor) { this.discountPriceMinor = discountPriceMinor; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getScheduledPublishAt() { return scheduledPublishAt; }
    public void setScheduledPublishAt(Instant scheduledPublishAt) { this.scheduledPublishAt = scheduledPublishAt; }
    public boolean isPreviewEnabled() { return previewEnabled; }
    public void setPreviewEnabled(boolean previewEnabled) { this.previewEnabled = previewEnabled; }
    public Integer getPreviewPagesCount() { return previewPagesCount; }
    public void setPreviewPagesCount(Integer previewPagesCount) { this.previewPagesCount = previewPagesCount; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public boolean isBestseller() { return bestseller; }
    public void setBestseller(boolean bestseller) { this.bestseller = bestseller; }
    public boolean isNewRelease() { return newRelease; }
    public void setNewRelease(boolean newRelease) { this.newRelease = newRelease; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getGooglePlayProductId() { return googlePlayProductId; }
    public void setGooglePlayProductId(String googlePlayProductId) { this.googlePlayProductId = googlePlayProductId; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public List<String> getPromoImages() { return promoImages; }
    public void setPromoImages(List<String> promoImages) { this.promoImages = promoImages; }
    public double getRatingAvg() { return ratingAvg; }
    public void setRatingAvg(double ratingAvg) { this.ratingAvg = ratingAvg; }
    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }
    public String getActiveContentVersionId() { return activeContentVersionId; }
    public void setActiveContentVersionId(String activeContentVersionId) { this.activeContentVersionId = activeContentVersionId; }
    public Map<String, String> getSeo() { return seo; }
    public void setSeo(Map<String, String> seo) { this.seo = seo; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
