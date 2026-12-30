package com.kqm.publishing.module.admin.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.infrastructure.persistence.mongo.document.*;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.*;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.books.service.BookCatalogService;
import com.kqm.publishing.module.content.adapter.CloudinaryImageService;
import com.kqm.publishing.module.content.adapter.PdfLogoWatermarkService;
import com.kqm.publishing.module.content.port.ObjectStoragePort;
import com.kqm.publishing.module.content.service.BookContentStorageService;
import com.kqm.publishing.module.devices.service.DeviceService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import com.kqm.publishing.module.orders.service.OrderPaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final BookMongoRepository bookRepo;
    private final BookContentVersionMongoRepository versionRepo;
    private final AuthorMongoRepository authorRepo;
    private final CategoryMongoRepository categoryRepo;
    private final UserMongoRepository userRepo;
    private final OrderMongoRepository orderRepo;
    private final PaymentMongoRepository paymentRepo;
    private final CouponMongoRepository couponRepo;
    private final DeviceReplacementRequestMongoRepository replacementRepo;
    private final ReviewMongoRepository reviewRepo;
    private final WebsiteContentMongoRepository cmsRepo;
    private final AppSettingMongoRepository settingRepo;
    private final AuditLogMongoRepository auditRepo;
    private final RoleMongoRepository roleRepo;
    private final DeviceService deviceService;
    private final NotificationService notificationService;
    private final OrderPaymentService orderPaymentService;
    private final ObjectStoragePort objectStorage;
    private final CloudinaryImageService cloudinaryImageService;
    private final PdfLogoWatermarkService pdfLogoWatermarkService;
    private final BookContentStorageService contentStorageService;
    private final AuditService auditService;

    public AdminController(
        BookMongoRepository bookRepo,
        BookContentVersionMongoRepository versionRepo,
        AuthorMongoRepository authorRepo,
        CategoryMongoRepository categoryRepo,
        UserMongoRepository userRepo,
        OrderMongoRepository orderRepo,
        PaymentMongoRepository paymentRepo,
        CouponMongoRepository couponRepo,
        DeviceReplacementRequestMongoRepository replacementRepo,
        ReviewMongoRepository reviewRepo,
        WebsiteContentMongoRepository cmsRepo,
        AppSettingMongoRepository settingRepo,
        AuditLogMongoRepository auditRepo,
        RoleMongoRepository roleRepo,
        DeviceService deviceService,
        NotificationService notificationService,
        OrderPaymentService orderPaymentService,
        ObjectStoragePort objectStorage,
        CloudinaryImageService cloudinaryImageService,
        PdfLogoWatermarkService pdfLogoWatermarkService,
        ObjectProvider<BookContentStorageService> contentStorageProvider,
        AuditService auditService
    ) {
        this.bookRepo = bookRepo;
        this.versionRepo = versionRepo;
        this.authorRepo = authorRepo;
        this.categoryRepo = categoryRepo;
        this.userRepo = userRepo;
        this.orderRepo = orderRepo;
        this.paymentRepo = paymentRepo;
        this.couponRepo = couponRepo;
        this.replacementRepo = replacementRepo;
        this.reviewRepo = reviewRepo;
        this.cmsRepo = cmsRepo;
        this.settingRepo = settingRepo;
        this.auditRepo = auditRepo;
        this.roleRepo = roleRepo;
        this.deviceService = deviceService;
        this.notificationService = notificationService;
        this.orderPaymentService = orderPaymentService;
        this.objectStorage = objectStorage;
        this.cloudinaryImageService = cloudinaryImageService;
        this.pdfLogoWatermarkService = pdfLogoWatermarkService;
        this.contentStorageService = contentStorageProvider.getIfAvailable();
        this.auditService = auditService;
    }

    // 1. Dashboard Summary (Real Backend Aggregates)
    @GetMapping("/dashboard/summary")
    public ApiResponse<Map<String, Object>> dashboardSummary() {
        long totalBooks = bookRepo.count();
        long publishedBooks = bookRepo.countByStatus("PUBLISHED");
        long draftBooks = bookRepo.countByStatus("DRAFT");
        long totalUsers = userRepo.count();
        long activeUsers = userRepo.countByStatus("ACTIVE");
        long totalOrders = orderRepo.count();
        long paidOrders = orderRepo.countByStatus("PAID");
        long successfulPayments = paymentRepo.countByStatus("CAPTURED");
        long pendingDeviceRequests = replacementRepo.countByStatus("PENDING");

        long totalRevenueMinor = orderRepo.findAll().stream()
            .filter(o -> "PAID".equals(o.getStatus()))
            .mapToLong(OrderDoc::getGrandTotalMinor)
            .sum();

        return ApiResponse.ok(Map.ofEntries(
            Map.entry("totalBooks", totalBooks),
            Map.entry("publishedBooks", publishedBooks),
            Map.entry("draftBooks", draftBooks),
            Map.entry("totalUsers", totalUsers),
            Map.entry("activeUsers", activeUsers),
            Map.entry("totalOrders", totalOrders),
            Map.entry("paidOrders", paidOrders),
            Map.entry("successfulPayments", successfulPayments),
            Map.entry("totalRevenueMinor", totalRevenueMinor),
            Map.entry("pendingDeviceRequests", pendingDeviceRequests),
            Map.entry("recentOrders", orderRepo.findAll().stream().limit(10).toList()),
            Map.entry("pendingReviews", reviewRepo.findByModerationStatusOrderByCreatedAtDesc("PENDING"))
        ));
    }

    // 2. Book Management
    @GetMapping("/books")
    public ApiResponse<List<BookDoc>> listAllBooks() {
        return ApiResponse.ok(bookRepo.findAll());
    }

    @PostMapping("/books")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<BookDoc> createBook(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestBody BookDoc doc,
        HttpServletRequest http
    ) {
        if (doc.getId() == null || doc.getId().isBlank()) doc.setId(UUID.randomUUID().toString());
        if (doc.getAuthorIds() == null || doc.getAuthorIds().isEmpty()) {
            authorRepo.findBySlug("dr-siva-kumar").ifPresent(a -> doc.setAuthorIds(List.of(a.getId())));
        }
        doc.setGooglePlayProductId(BookCatalogService.resolvePlayProductId(doc));
        doc.setCreatedAt(Instant.now());
        doc.setUpdatedAt(Instant.now());
        BookDoc saved = bookRepo.save(doc);
        if ("PUBLISHED".equalsIgnoreCase(saved.getStatus())) {
            notificationService.recordBroadcastNotification(
                "NEW_BOOK_RELEASE",
                "New Edition Published: " + saved.getTitle(),
                "Explore this new medical publication in the JSS app.",
                Map.of("actionRoute", "book_details", "bookSlug", saved.getSlug() != null ? saved.getSlug() : "")
            );
        }
        auditService.record("ADMIN", principal.userId(), http.getRemoteAddr(), "BOOK_CREATED", "BOOK", saved.getId(), saved.getTitle());
        return ApiResponse.ok(saved);
    }

    @PutMapping("/books/{bookId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<BookDoc> updateBook(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @RequestBody BookDoc update,
        HttpServletRequest http
    ) {
        BookDoc existing = bookRepo.findById(bookId)
            .orElseThrow(() -> AppException.notFound("BOOK_NOT_FOUND", "Book not found."));
        update.setId(existing.getId());
        update.setGooglePlayProductId(BookCatalogService.resolvePlayProductId(update));
        update.setCreatedAt(existing.getCreatedAt());
        update.setUpdatedAt(Instant.now());
        BookDoc saved = bookRepo.save(update);
        auditService.record("ADMIN", principal.userId(), http.getRemoteAddr(), "BOOK_UPDATED", "BOOK", bookId, saved.getTitle());
        return ApiResponse.ok(saved);
    }

    @PostMapping("/books/{bookId}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<BookDoc> changeBookStatus(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @RequestBody Map<String, String> body,
        HttpServletRequest http
    ) {
        BookDoc book = bookRepo.findById(bookId)
            .orElseThrow(() -> AppException.notFound("BOOK_NOT_FOUND", "Book not found."));
        String status = body.getOrDefault("status", "DRAFT");
        book.setStatus(status);
        if ("SCHEDULED".equals(status) && body.containsKey("scheduledPublishAt")) {
            book.setScheduledPublishAt(Instant.parse(body.get("scheduledPublishAt")));
        }
        book.setUpdatedAt(Instant.now());
        BookDoc saved = bookRepo.save(book);
        if ("PUBLISHED".equalsIgnoreCase(status)) {
            notificationService.recordBroadcastNotification(
                "NEW_BOOK_RELEASE",
                "Now Available: " + saved.getTitle(),
                "A newly published edition by Dr. Siva Kumar is ready to explore in JSS.",
                Map.of("actionRoute", "book_details", "bookSlug", saved.getSlug() != null ? saved.getSlug() : "")
            );
        }
        auditService.record("ADMIN", principal.userId(), http.getRemoteAddr(), "BOOK_STATUS_" + status, "BOOK", bookId, book.getTitle());
        return ApiResponse.ok(saved);
    }

    @PostMapping("/books/cover-upload")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<Map<String, String>> uploadBookCoverImage(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestParam("file") MultipartFile file,
        HttpServletRequest http
    ) {
        if (file == null || file.isEmpty()) {
            throw AppException.badRequest("EMPTY_FILE", "Please select a cover image file.");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw AppException.badRequest("FILE_TOO_LARGE", "Cover image must be 5 MB or smaller.");
        }
        String ct = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        String ext = switch (ct) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/jpeg", "image/jpg" -> ".jpg";
            default -> {
                String orig = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
                if (orig.endsWith(".png")) yield ".png";
                if (orig.endsWith(".webp")) yield ".webp";
                if (orig.endsWith(".jpg") || orig.endsWith(".jpeg")) yield ".jpg";
                throw AppException.badRequest("INVALID_IMAGE_TYPE", "Only PNG, JPG, and WebP cover images are supported.");
            }
        };
        String fileName = "cover-" + UUID.randomUUID() + ext;
        String mimeType = ct.isBlank() ? ("png".equals(ext.substring(1)) ? "image/png" : "image/jpeg") : ct;
        try {
            byte[] bytes = file.getBytes();
            String coverUrl;
            if (cloudinaryImageService.isConfigured()) {
                coverUrl = cloudinaryImageService.uploadImage(bytes, fileName, mimeType, "covers", null);
            } else {
                Path coversDir = Path.of("local-dev-storage", "covers").toAbsolutePath().normalize();
                Files.createDirectories(coversDir);
                Files.write(coversDir.resolve(fileName), bytes);
                if (objectStorage.isExternalStorageConfigured()) {
                    objectStorage.putPublicObject("covers/" + fileName, new java.io.ByteArrayInputStream(bytes), bytes.length, mimeType);
                }
                coverUrl = "/api/v1/books/covers/" + fileName;
            }
            auditService.record("ADMIN", principal.userId(), http.getRemoteAddr(), "COVER_UPLOADED", "BOOK_COVER", fileName, coverUrl);
            return ApiResponse.ok(Map.of("coverUrl", coverUrl, "fileName", fileName));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw AppException.badRequest("COVER_UPLOAD_FAILED", "Unable to store cover image: " + ex.getMessage());
        }
    }

    @PostMapping("/authors/portrait-upload")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<Map<String, String>> uploadAuthorPortrait(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestParam("file") MultipartFile file,
        HttpServletRequest http
    ) {
        if (file == null || file.isEmpty()) {
            throw AppException.badRequest("EMPTY_FILE", "Please select a portrait image file.");
        }
        String ct = file.getContentType() != null ? file.getContentType().toLowerCase() : "image/jpeg";
        String ext = ct.contains("png") ? ".png" : ct.contains("webp") ? ".webp" : ".jpg";
        String fileName = "author-" + UUID.randomUUID() + ext;
        try {
            byte[] bytes = file.getBytes();
            String portraitUrl;
            if (cloudinaryImageService.isConfigured()) {
                portraitUrl = cloudinaryImageService.uploadImage(bytes, fileName, ct, "authors", null);
            } else {
                Path coversDir = Path.of("local-dev-storage", "covers").toAbsolutePath().normalize();
                Files.createDirectories(coversDir);
                Files.write(coversDir.resolve(fileName), bytes);
                portraitUrl = "/api/v1/books/covers/" + fileName;
            }
            auditService.record("ADMIN", principal.userId(), http.getRemoteAddr(), "PORTRAIT_UPLOADED", "AUTHOR_PORTRAIT", fileName, portraitUrl);
            return ApiResponse.ok(Map.of("portraitUrl", portraitUrl, "fileName", fileName));
        } catch (Exception ex) {
            throw AppException.badRequest("PORTRAIT_UPLOAD_FAILED", "Unable to upload portrait: " + ex.getMessage());
        }
    }

    @PostMapping("/books/{bookId}/content-upload-direct")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<BookContentVersionDoc> uploadBookContentDirect(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @RequestParam("file") MultipartFile file,
        @RequestParam(defaultValue = "PDF") String format,
        HttpServletRequest http
    ) {
        BookDoc book = bookRepo.findById(bookId)
            .orElseThrow(() -> AppException.notFound("BOOK_NOT_FOUND", "Book not found."));
        String normalizedFormat = format.toUpperCase();
        if (!List.of("EPUB", "PDF").contains(normalizedFormat)) {
            throw AppException.badRequest("INVALID_FORMAT", "Only EPUB and PDF are supported.");
        }
        if (file == null || file.isEmpty()) {
            throw AppException.badRequest("EMPTY_FILE", "Please select an EPUB or PDF file.");
        }
        String origName = file.getOriginalFilename() != null ? file.getOriginalFilename().replaceAll("[^a-zA-Z0-9._-]", "_") : "edition." + normalizedFormat.toLowerCase();
        String key = "books/" + bookId + "-" + UUID.randomUUID() + "-" + origName;
        try {
            byte[] rawBytes = file.getBytes();
            byte[] bytes = rawBytes;
            int resolvedPages = book.getPageCount() != null ? book.getPageCount() : 1;
            if ("PDF".equals(normalizedFormat)) {
                PdfLogoWatermarkService.WatermarkedPdfResult watermarked = pdfLogoWatermarkService.applyAndInspect(rawBytes);
                bytes = watermarked.bytes();
                if (watermarked.pageCount() > 0) {
                    resolvedPages = watermarked.pageCount();
                }
            }
            String ct = "PDF".equals(normalizedFormat) ? "application/pdf" : "application/epub+zip";
            if (contentStorageService != null) {
                contentStorageService.saveContent(key, bytes, ct);
            } else {
                Path baseDir = Path.of("local-dev-storage").toAbsolutePath().normalize();
                Path target = baseDir.resolve(key).normalize();
                Files.createDirectories(target.getParent());
                Files.write(target, bytes);
            }
            if (objectStorage.isExternalStorageConfigured()) {
                objectStorage.putPrivateObject(key, new java.io.ByteArrayInputStream(bytes), bytes.length, ct);
            }
            versionRepo.findByBookIdAndActiveTrue(bookId).ifPresent(prev -> {
                prev.setActive(false);
                versionRepo.save(prev);
            });
            BookContentVersionDoc version = new BookContentVersionDoc();
            version.setId(UUID.randomUUID().toString());
            version.setBookId(bookId);
            version.setVersionNumber(1);
            version.setFormat(normalizedFormat);
            version.setStorageProvider(objectStorage.isExternalStorageConfigured() ? "s3" : "gridfs-mongo");
            version.setObjectKey(key);
            version.setSizeBytes(bytes.length);
            version.setPageCount(resolvedPages);
            version.setMalwareScanStatus("CLEAN");
            version.setUploadedByAdminId(principal.userId());
            version.setActive(true);
            BookContentVersionDoc saved = versionRepo.save(version);
            book.setActiveContentVersionId(saved.getId());
            book.setFormat(normalizedFormat);
            book.setPageCount(resolvedPages);
            book.setUpdatedAt(Instant.now());
            bookRepo.save(book);
            auditService.record("ADMIN", principal.userId(), http.getRemoteAddr(), "BOOK_CONTENT_UPLOADED", "BOOK", bookId, origName);
            return ApiResponse.ok(saved);
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw AppException.badRequest("CONTENT_UPLOAD_FAILED", "Unable to store book edition file: " + ex.getMessage());
        }
    }

    public record PresignedUploadRequest(@NotBlank String contentType, @NotBlank String format, @NotBlank String fileName) {}

    @PostMapping("/books/{bookId}/content-upload-url")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<Map<String, String>> generateBookContentUploadUrl(
        @PathVariable String bookId,
        @Valid @RequestBody PresignedUploadRequest req
    ) {
        if (!List.of("EPUB", "PDF").contains(req.format().toUpperCase())) {
            throw AppException.badRequest("INVALID_FORMAT", "Only EPUB and PDF are supported.");
        }
        String key = "books/" + bookId + "/" + UUID.randomUUID() + "-" + req.fileName().replaceAll("[^a-zA-Z0-9._-]", "_");
        String uploadUrl = objectStorage.generatePrivateUploadUrl(key, req.contentType(), Duration.ofMinutes(15));
        return ApiResponse.ok(Map.of("objectKey", key, "uploadUrl", uploadUrl));
    }

    @PostMapping("/books/{bookId}/versions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<BookContentVersionDoc> registerContentVersion(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @RequestBody BookContentVersionDoc version
    ) {
        BookDoc book = bookRepo.findById(bookId)
            .orElseThrow(() -> AppException.notFound("BOOK_NOT_FOUND", "Book not found."));
        versionRepo.findByBookIdAndActiveTrue(bookId).ifPresent(prev -> {
            prev.setActive(false);
            versionRepo.save(prev);
        });
        version.setBookId(bookId);
        version.setUploadedByAdminId(principal.userId());
        version.setActive(true);
        BookContentVersionDoc saved = versionRepo.save(version);
        book.setActiveContentVersionId(saved.getId());
        book.setFormat(saved.getFormat());
        bookRepo.save(book);
        return ApiResponse.ok(saved);
    }

    // 3. Authors, Categories & Coupons
    @GetMapping("/authors")
    public ApiResponse<List<AuthorDoc>> listAuthors() {
        return ApiResponse.ok(authorRepo.findAll());
    }

    @PostMapping("/authors")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER')")
    public ApiResponse<AuthorDoc> saveAuthor(@RequestBody AuthorDoc author) {
        author.setUpdatedAt(Instant.now());
        return ApiResponse.ok(authorRepo.save(author));
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryDoc>> listCategories() {
        return ApiResponse.ok(categoryRepo.findAll());
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','BOOK_MANAGER','CONTENT_MANAGER')")
    public ApiResponse<CategoryDoc> saveCategory(@RequestBody CategoryDoc category) {
        category.setUpdatedAt(Instant.now());
        return ApiResponse.ok(categoryRepo.save(category));
    }

    @GetMapping("/coupons")
    public ApiResponse<List<CouponDoc>> listCoupons() {
        return ApiResponse.ok(couponRepo.findAll());
    }

    @PostMapping("/coupons")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','FINANCE_MANAGER')")
    public ApiResponse<CouponDoc> saveCoupon(@RequestBody CouponDoc coupon) {
        return ApiResponse.ok(couponRepo.save(coupon));
    }

    // 4. Customers
    @GetMapping("/customers")
    public ApiResponse<List<UserDoc>> listCustomers() {
        return ApiResponse.ok(userRepo.findAll());
    }

    @PostMapping("/customers/{userId}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','CUSTOMER_SUPPORT')")
    public ApiResponse<UserDoc> updateCustomerStatus(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String userId,
        @RequestBody Map<String, String> body,
        HttpServletRequest http
    ) {
        UserDoc user = userRepo.findById(userId)
            .orElseThrow(() -> AppException.notFound("USER_NOT_FOUND", "Customer not found."));
        String status = body.getOrDefault("status", "ACTIVE");
        if (!List.of("ACTIVE","SUSPENDED").contains(status) || "DELETING".equals(user.getStatus())) {
            throw AppException.conflict("INVALID_STATUS", "Cannot apply that account status.");
        }
        user.setStatus(status);
        user.setUpdatedAt(Instant.now());
        auditService.record("ADMIN", principal.userId(), http.getRemoteAddr(), "CUSTOMER_STATUS_" + status, "USER", userId, "");
        return ApiResponse.ok(userRepo.save(user));
    }

    // 5. Orders & Refunds
    @GetMapping("/orders")
    public ApiResponse<List<OrderDoc>> listOrders() {
        return ApiResponse.ok(orderRepo.findAll());
    }

    @PostMapping("/orders/{orderId}/refund")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','FINANCE_MANAGER')")
    public ApiResponse<Map<String, Boolean>> refundOrder(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String orderId,
        @RequestBody Map<String, String> body
    ) {
        orderPaymentService.issueAdminRefund(orderId, principal.userId(), body.getOrDefault("reason", "Admin refund"));
        return ApiResponse.ok(Map.of("refunded", true));
    }

    // 6. Device Replacement Requests
    @GetMapping("/device-requests")
    public ApiResponse<List<DeviceReplacementRequestDoc>> listDeviceRequests(
        @RequestParam(defaultValue = "PENDING") String status
    ) {
        return ApiResponse.ok(replacementRepo.findByStatusOrderByCreatedAtDesc(status));
    }

    public record ReviewDeviceRequest(@NotBlank String decision, String note) {}

    @PostMapping("/device-requests/{requestId}/review")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','CUSTOMER_SUPPORT')")
    public ApiResponse<DeviceReplacementRequestDoc> reviewDeviceRequest(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String requestId,
        @Valid @RequestBody ReviewDeviceRequest req,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(deviceService.reviewReplacementRequest(
            requestId, principal.userId(), req.decision(), req.note(), http.getRemoteAddr()
        ));
    }

    // 7. Review Moderation
    @GetMapping("/reviews/moderation")
    public ApiResponse<List<ReviewDoc>> listReviewsForModeration(@RequestParam(defaultValue = "PENDING") String status) {
        return ApiResponse.ok(reviewRepo.findByModerationStatusOrderByCreatedAtDesc(status));
    }

    @PostMapping("/reviews/{reviewId}/moderate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','CUSTOMER_SUPPORT','CONTENT_MANAGER')")
    public ApiResponse<ReviewDoc> moderateReview(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String reviewId,
        @RequestBody Map<String, String> body
    ) {
        ReviewDoc rev = reviewRepo.findById(reviewId)
            .orElseThrow(() -> AppException.notFound("REVIEW_NOT_FOUND", "Review not found."));
        rev.setModerationStatus(body.getOrDefault("status", "APPROVED"));
        rev.setModerationNote(body.get("note"));
        rev.setModeratedByAdminId(principal.userId());
        rev.setModeratedAt(Instant.now());
        rev.setUpdatedAt(Instant.now());
        ReviewDoc saved = reviewRepo.save(rev);
        if (saved.getBookId() != null) {
            bookRepo.findById(saved.getBookId()).ifPresent(book -> {
                List<ReviewDoc> approved = reviewRepo.findByBookIdAndModerationStatusOrderByCreatedAtDesc(book.getId(), "APPROVED");
                int count = approved.size();
                double avg = count > 0
                    ? approved.stream().mapToInt(ReviewDoc::getRating).average().orElse(0.0)
                    : 0.0;
                book.setReviewCount(count);
                book.setRatingAvg(Math.round(avg * 10.0) / 10.0);
                bookRepo.save(book);
            });
        }
        return ApiResponse.ok(saved);
    }

    // 8. CMS, Settings, Roles & Audit Logs
    @PutMapping("/cms/{sectionKey}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','CONTENT_MANAGER')")
    public ApiResponse<WebsiteContentDoc> saveCmsSection(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String sectionKey,
        @RequestBody Map<String, Object> content
    ) {
        WebsiteContentDoc doc = cmsRepo.findBySectionKey(sectionKey).orElseGet(WebsiteContentDoc::new);
        doc.setSectionKey(sectionKey);
        doc.setContent(content);
        doc.setPublished(true);
        doc.setUpdatedByAdminId(principal.userId());
        doc.setUpdatedAt(Instant.now());
        return ApiResponse.ok(cmsRepo.save(doc));
    }

    @PutMapping("/settings/{settingKey}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR')")
    public ApiResponse<AppSettingDoc> saveSetting(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String settingKey,
        @RequestBody Map<String, Object> value
    ) {
        AppSettingDoc doc = settingRepo.findBySettingKey(settingKey).orElseGet(AppSettingDoc::new);
        doc.setSettingKey(settingKey);
        doc.setValue(value);
        doc.setUpdatedByAdminId(principal.userId());
        doc.setUpdatedAt(Instant.now());
        auditService.record("ADMIN", principal.userId(), "", "SETTING_UPDATED", "SETTING", settingKey, "");
        return ApiResponse.ok(settingRepo.save(doc));
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleDoc>> listRoles() {
        return ApiResponse.ok(roleRepo.findAll());
    }

    @GetMapping("/audit-logs")
    public ApiResponse<List<AuditLogDoc>> recentAuditLogs() {
        return ApiResponse.ok(auditRepo.findTop100ByOrderByCreatedAtDesc());
    }

    @PostMapping("/notifications/broadcast")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR','CONTENT_MANAGER')")
    public ApiResponse<NotificationDoc> broadcastNotification(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestBody Map<String, String> body,
        HttpServletRequest http
    ) {
        String title = body != null ? body.getOrDefault("title", "").trim() : "";
        String message = body != null ? body.getOrDefault("body", "").trim() : "";
        if (title.isBlank() || message.isBlank()) {
            throw AppException.badRequest("INVALID_NOTIFICATION", "Both title and body are required.");
        }
        String actionRoute = body.getOrDefault("actionRoute", "explore");
        String bookSlug = body.getOrDefault("bookSlug", "");
        NotificationDoc doc = notificationService.recordBroadcastNotification(
            "ANNOUNCEMENT",
            title,
            message,
            bookSlug.isBlank()
                ? Map.of("actionRoute", actionRoute)
                : Map.of("actionRoute", "book_details", "bookSlug", bookSlug)
        );
        auditService.record("ADMIN", principal.userId(), http.getRemoteAddr(), "NOTIFICATION_BROADCAST", "NOTIFICATION", doc.getId(), title);
        return ApiResponse.ok(doc);
    }
}
