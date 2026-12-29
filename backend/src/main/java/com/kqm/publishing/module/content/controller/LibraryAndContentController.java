package com.kqm.publishing.module.content.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.module.content.service.SampleEdition;
import com.kqm.publishing.module.auth.service.PlayReviewAccountService;
import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.common.security.HmacUtil;
import com.kqm.publishing.common.security.RateLimitService;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookContentVersionDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.EntitlementDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.ReadingProgressDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.ReadingProgressMongoRepository;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.books.service.BookCatalogService;
import com.kqm.publishing.module.content.port.ObjectStoragePort;
import com.kqm.publishing.module.content.service.BookContentStorageService;
import com.kqm.publishing.module.devices.service.DeviceService;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/library")
public class LibraryAndContentController {
    private final EntitlementService entitlementService;
    private final DeviceService deviceService;
    private final BookMongoRepository bookRepo;
    private final BookContentVersionMongoRepository versionRepo;
    private final ReadingProgressMongoRepository progressRepo;
    private final BookCatalogService catalogService;
    private final ObjectStoragePort objectStorage;
    private final RateLimitService rateLimitService;
    private final AuditService auditService;
    private final AppProperties properties;
    private final BookContentStorageService contentStorageService;

    public record LibraryBookItem(
            BookCatalogService.BookDto book,
            double percentComplete,
            int currentPage,
            Instant lastReadAt,
            Instant grantedAt) {
    }

    public record ContentAccessTokenResponse(
            String bookId,
            String format,
            String signedUrl,
            Instant expiresAt,
            String sha256,
            String tocJson) {
    }

    public LibraryAndContentController(
            EntitlementService entitlementService,
            DeviceService deviceService,
            BookMongoRepository bookRepo,
            BookContentVersionMongoRepository versionRepo,
            ReadingProgressMongoRepository progressRepo,
            BookCatalogService catalogService,
            ObjectStoragePort objectStorage,
            RateLimitService rateLimitService,
            AuditService auditService,
            AppProperties properties) {
        this(entitlementService, deviceService, bookRepo, versionRepo, progressRepo,
                catalogService, objectStorage, rateLimitService, auditService, properties, null);
    }

    @Autowired
    public LibraryAndContentController(
            EntitlementService entitlementService,
            DeviceService deviceService,
            BookMongoRepository bookRepo,
            BookContentVersionMongoRepository versionRepo,
            ReadingProgressMongoRepository progressRepo,
            BookCatalogService catalogService,
            ObjectStoragePort objectStorage,
            RateLimitService rateLimitService,
            AuditService auditService,
            AppProperties properties,
            ObjectProvider<BookContentStorageService> contentStorageProvider) {
        this.entitlementService = entitlementService;
        this.deviceService = deviceService;
        this.bookRepo = bookRepo;
        this.versionRepo = versionRepo;
        this.progressRepo = progressRepo;
        this.catalogService = catalogService;
        this.objectStorage = objectStorage;
        this.rateLimitService = rateLimitService;
        this.auditService = auditService;
        this.properties = properties;
        this.contentStorageService = contentStorageProvider != null ? contentStorageProvider.getIfAvailable() : null;
    }

    @Autowired(required = false)
    private PlayReviewAccountService demoAccounts;

    @GetMapping
    public ApiResponse<List<LibraryBookItem>> myLibrary(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        if (demoAccounts != null && demoAccounts.isReviewerEmail(principal.email())) {
            demoAccounts.ensureSamples(principal.userId());
        }
        List<EntitlementDoc> active = entitlementService.getUserActiveEntitlements(principal.userId());
        List<LibraryBookItem> items = active.stream()
                .map(e -> {
                    BookDoc book = bookRepo.findById(e.getBookId()).orElse(null);
                    if (book == null)
                        return null;
                    ReadingProgressDoc prog = progressRepo.findByUserIdAndBookId(principal.userId(), book.getId())
                            .orElse(null);
                    return new LibraryBookItem(
                            catalogService.toDto(book),
                            prog != null ? prog.getPercentComplete() : 0.0,
                            prog != null ? prog.getCurrentPage() : 0,
                            prog != null ? prog.getLastReadAt() : null,
                            e.getGrantedAt());
                })
                .filter(item -> item != null)
                .toList();
        return ApiResponse.ok(items);
    }

    @PostMapping("/{bookId}/access-token")
    public ApiResponse<ContentAccessTokenResponse> requestContentAccess(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable String bookId,
            HttpServletRequest http) {
        rateLimitService.checkLimit("content-access:" + principal.userId(), 120, Duration.ofMinutes(10));

        // 1. Verify active entitlement
        if (!entitlementService.hasActiveEntitlement(principal.userId(), bookId)) {
            throw AppException.forbidden("NO_ENTITLEMENT",
                    "You do not hold an active purchase entitlement for this book.");
        }

        // 2. Verify session belongs to an active mobile device
        if (!deviceService.isDeviceActiveForUser(principal.userId(), principal.deviceId())) {
            throw AppException.forbidden("DEVICE_NOT_ACTIVE",
                    "Content access requires an active registered JSS mobile device.");
        }

        BookContentVersionDoc version = versionRepo.findByBookIdAndActiveTrue(bookId).orElse(null);
        if (version == null) {
            throw AppException.notFound("CONTENT_UNAVAILABLE", "Digital edition content is not uploaded yet.");
        }

        if (!"CLEAN".equals(version.getMalwareScanStatus())) {
            throw AppException.forbidden("CONTENT_QUARANTINED", "Book file failed security verification.");
        }

        Duration ttl = Duration.ofSeconds(properties.storage().presignTtlSeconds());
        Instant expiresAt = Instant.now().plus(ttl);
        String signedUrl = serverHosted(version) ? null : objectStorage.generatePrivateDownloadUrl(version.getObjectKey(), ttl);
        if (signedUrl == null || signedUrl.contains("/private-signed-unavailable/")) {
            long expEpoch = expiresAt.getEpochSecond();
            String sig = HmacUtil.hmacSha256Hex(
                    principal.userId() + ":" + bookId + ":" + version.getObjectKey() + ":" + expEpoch,
                    properties.security().jwtSecret());
            String baseOrigin = http.getScheme() + "://" + http.getServerName() +
                    ((http.getServerPort() == 80 || http.getServerPort() == 443) ? "" : ":" + http.getServerPort());
            signedUrl = baseOrigin + "/api/v1/library/" + bookId + "/dev-content?exp=" + expEpoch + "&sig=" + sig;
        }

        auditService.record(
                "USER",
                principal.userId(),
                http.getRemoteAddr(),
                "CONTENT_ACCESSED",
                "BOOK",
                bookId,
                "Issued " + ttl.toSeconds() + "s signed access for device=" + principal.deviceId());

        return ApiResponse.ok(new ContentAccessTokenResponse(
                bookId,
                version.getFormat(),
                signedUrl,
                expiresAt,
                version.getSha256(),
                version.getTocJson()));
    }

    private static boolean serverHosted(BookContentVersionDoc version) {
        return SampleEdition.PROVIDER.equals(version.getStorageProvider())
                || "gridfs-mongo".equals(version.getStorageProvider());
    }

    @GetMapping("/{bookId}/dev-content")
    public ResponseEntity<Resource> streamLocalDevContent(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable String bookId,
            @RequestParam("exp") long expEpoch,
            @RequestParam("sig") String sig) {

        if (Instant.now().getEpochSecond() > expEpoch) {
            throw AppException.unauthorized("TOKEN_EXPIRED", "Content access link has expired.");
        }
        if (!entitlementService.hasActiveEntitlement(principal.userId(), bookId)) {
            throw AppException.forbidden("NO_ENTITLEMENT", "Active entitlement required.");
        }
        if (!deviceService.isDeviceActiveForUser(principal.userId(), principal.deviceId())) {
            throw AppException.forbidden("DEVICE_NOT_ACTIVE", "Active bound device required.");
        }
        BookContentVersionDoc version = versionRepo.findByBookIdAndActiveTrue(bookId)
                .orElseThrow(
                        () -> AppException.notFound("CONTENT_UNAVAILABLE", "Digital edition content unavailable."));
        if (!"CLEAN".equals(version.getMalwareScanStatus())) {
            throw AppException.forbidden("CONTENT_QUARANTINED", "Book file failed security verification.");
        }

        if (!serverHosted(version) && objectStorage.isExternalStorageConfigured()) {
            throw AppException.forbidden("DEV_STREAM_DISABLED", "Use the signed storage URL.");
        }
        String payloadToSign = principal.userId() + ":" + bookId + ":" + version.getObjectKey() + ":" + expEpoch;
        if (!HmacUtil.verifyHmacSha256Hex(payloadToSign, properties.security().jwtSecret(), sig)) {
            throw AppException.unauthorized("INVALID_SIGNATURE", "Invalid content access signature.");
        }

        try {
            byte[] bytes = null;
            if (SampleEdition.PROVIDER.equals(version.getStorageProvider())) {
                bytes = SampleEdition.read(version);
            } else if (contentStorageService != null) {
                BookDoc book = bookRepo.findById(bookId).orElse(null);
                bytes = contentStorageService.loadOrRecoverContent(book, version);
            } else {
                Path baseDir = Path.of("local-dev-storage").toAbsolutePath().normalize();
                Path targetFile = baseDir.resolve(version.getObjectKey()).normalize();
                if (targetFile.startsWith(baseDir) && Files.exists(targetFile)) {
                    bytes = Files.readAllBytes(targetFile);
                }
            }
            if (bytes == null || bytes.length == 0) {
                throw AppException.notFound("CONTENT_FILE_MISSING", "Sample book asset not found on disk.");
            }
            MediaType type = "PDF".equalsIgnoreCase(version.getFormat())
                    ? MediaType.APPLICATION_PDF
                    : MediaType.parseMediaType("application/epub+zip");
            return ResponseEntity.ok()
                    .contentType(type)
                    .body(new ByteArrayResource(bytes));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw AppException.notFound("CONTENT_READ_ERROR", "Unable to read local sample book content.");
        }
    }
}
