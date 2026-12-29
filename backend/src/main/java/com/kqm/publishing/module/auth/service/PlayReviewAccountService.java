package com.kqm.publishing.module.auth.service;

import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.EntitlementDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.OrderDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.EntitlementMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.OrderMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.content.service.BookContentStorageService;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Manages dedicated demo/review accounts for Google Play Console app-access verification:
 * accepts a configured static 6-digit OTP without external email delivery,
 * ensures a completed profile, and records PAID sample orders + ACTIVE entitlements in My Library.
 */
@Service
public class PlayReviewAccountService {
    private static final String SOURCE_TYPE = "PLAY_REVIEW_PURCHASE";

    private final UserMongoRepository userRepo;
    private final UserProfileMongoRepository profileRepo;
    private final BookMongoRepository bookRepo;
    private final BookContentVersionMongoRepository versionRepo;
    private final OrderMongoRepository orderRepo;
    private final EntitlementMongoRepository entitlementRepo;
    private final EntitlementService entitlementService;
    private final NotificationService notificationService;
    private final BookContentStorageService contentStorageService;

    @Value("${app.play-review.enabled:true}")
    private boolean enabled = true;

    @Value("${app.play-review.email:reviewer@pathologyprasuna.com,playreview@pathologyprasuna.com}")
    private String reviewerEmails = "reviewer@pathologyprasuna.com,playreview@pathologyprasuna.com";

    @Value("${app.play-review.otp:482910}")
    private String reviewerOtp = "482910";

    @Value("${app.play-review.books-limit:4}")
    private int booksLimit = 4;

    public PlayReviewAccountService(
        UserMongoRepository userRepo,
        UserProfileMongoRepository profileRepo,
        BookMongoRepository bookRepo,
        BookContentVersionMongoRepository versionRepo,
        OrderMongoRepository orderRepo,
        EntitlementMongoRepository entitlementRepo,
        EntitlementService entitlementService,
        ObjectProvider<NotificationService> notificationServiceProvider,
        ObjectProvider<BookContentStorageService> contentStorageProvider
    ) {
        this.userRepo = userRepo;
        this.profileRepo = profileRepo;
        this.bookRepo = bookRepo;
        this.versionRepo = versionRepo;
        this.orderRepo = orderRepo;
        this.entitlementRepo = entitlementRepo;
        this.entitlementService = entitlementService;
        this.notificationService = notificationServiceProvider != null
            ? notificationServiceProvider.getIfAvailable()
            : null;
        this.contentStorageService = contentStorageProvider != null
            ? contentStorageProvider.getIfAvailable()
            : null;
    }

    public List<String> getConfiguredReviewerEmails() {
        if (!enabled || reviewerEmails == null || reviewerEmails.isBlank()) {
            return List.of();
        }
        return Arrays.stream(reviewerEmails.split(","))
            .map(e -> e.trim().toLowerCase(Locale.ROOT))
            .filter(e -> !e.isEmpty())
            .distinct()
            .toList();
    }

    public boolean isReviewerEmail(String rawEmail) {
        if (!enabled || rawEmail == null || rawEmail.isBlank()) {
            return false;
        }
        String candidate = rawEmail.trim().toLowerCase(Locale.ROOT);
        return getConfiguredReviewerEmails().contains(candidate);
    }

    public void verifyReviewerOtp(String rawOtp) {
        String candidate = rawOtp == null ? "" : rawOtp.trim();
        String expected = reviewerOtp == null ? "" : reviewerOtp.trim();
        boolean valid = !expected.isEmpty() && MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8),
            candidate.getBytes(StandardCharsets.UTF_8)
        );
        if (!valid) {
            throw AppException.unauthorized("OTP_INVALID", "Incorrect verification code.");
        }
    }

    public UserDoc ensureReviewerUserAndEntitlements() {
        List<String> configured = getConfiguredReviewerEmails();
        if (configured.isEmpty()) {
            return null;
        }
        UserDoc primary = null;
        for (String email : configured) {
            UserDoc provisioned = ensureReviewerUserAndEntitlements(email);
            if (primary == null) {
                primary = provisioned;
            }
        }
        return primary;
    }

    public UserDoc ensureReviewerUserAndEntitlements(String rawEmail) {
        if (!enabled || rawEmail == null || rawEmail.isBlank()) {
            return null;
        }
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        UserDoc user = userRepo.findByEmailIgnoreCase(normalizedEmail).orElseGet(() -> {
            UserDoc created = new UserDoc();
            created.setEmail(normalizedEmail);
            created.setEmailVerified(true);
            created.setStatus("ACTIVE");
            return userRepo.save(created);
        });

        boolean userChanged = false;
        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
            userChanged = true;
        }
        if ("SUSPENDED".equals(user.getStatus()) || "DELETED".equals(user.getStatus())) {
            user.setStatus("ACTIVE");
            userChanged = true;
        }
        if (userChanged) {
            user.setUpdatedAt(Instant.now());
            user = userRepo.save(user);
        }

        final String userId = user.getId();
        UserProfileDoc profile = profileRepo.findByUserId(userId).orElseGet(() -> {
            UserProfileDoc p = new UserProfileDoc();
            p.setUserId(userId);
            return p;
        });
        if (!profile.isProfileCompleted() || profile.getFullName() == null || profile.getFullName().isBlank()) {
            profile.setFullName("Google Play Reviewer");
            if (profile.getDateOfBirth() == null || profile.getDateOfBirth().isBlank()) {
                profile.setDateOfBirth("1990-01-15");
            }
            if (profile.getContactEmail() == null || profile.getContactEmail().isBlank()) {
                profile.setContactEmail(normalizedEmail);
            }
            if (profile.getInstitutionOrRole() == null || profile.getInstitutionOrRole().isBlank()) {
                profile.setInstitutionOrRole("Google Play Review Team");
            }
            if (profile.getCountry() == null || profile.getCountry().isBlank()) {
                profile.setCountry("India");
            }
            profile.setProfileCompleted(true);
            profile.setUpdatedAt(Instant.now());
            profileRepo.save(profile);
        }

        seedPurchasedBooks(userId, normalizedEmail);
        return user;
    }

    private void seedPurchasedBooks(String userId, String email) {
        int limit = Math.max(1, booksLimit);
        List<BookDoc> published = bookRepo.findByStatus("PUBLISHED");
        if (published == null || published.isEmpty()) {
            return;
        }

        // Prioritize published books that have active digital content uploaded so reviewer can open & read immediately
        List<BookDoc> purchasedBooks = published.stream()
            .sorted(Comparator.comparingInt((BookDoc b) ->
                versionRepo.findByBookIdAndActiveTrue(b.getId()).isPresent() ? 0 : 1))
            .limit(limit)
            .toList();

        if (purchasedBooks.isEmpty()) {
            return;
        }

        String orderNumber = "ORD-PLAY-" + Integer.toUnsignedString(email.hashCode(), 16).toUpperCase(Locale.ROOT);
        OrderDoc reviewOrder = orderRepo.findByOrderNumber(orderNumber).orElseGet(() -> {
            long subtotal = purchasedBooks.stream().mapToLong(this::resolveBookPriceMinor).sum();
            List<OrderDoc.OrderLineItem> lineItems = purchasedBooks.stream()
                .map(b -> {
                    long price = resolveBookPriceMinor(b);
                    return new OrderDoc.OrderLineItem(
                        b.getId(),
                        b.getTitle(),
                        price,
                        price,
                        0L,
                        0L
                    );
                })
                .toList();

            OrderDoc order = new OrderDoc();
            order.setOrderNumber(orderNumber);
            order.setUserId(userId);
            order.setItems(lineItems);
            order.setCouponCode("PLAYREVIEW");
            order.setSubtotalMinor(subtotal);
            order.setDiscountTotalMinor(subtotal);
            order.setTaxTotalMinor(0L);
            order.setGrandTotalMinor(0L);
            order.setCurrency("INR");
            order.setStatus("PAID");
            order.setInvoiceNumber("INV-" + orderNumber);
            order.setBillingAddress(Map.of(
                "name", "Google Play Reviewer",
                "email", email,
                "country", "India"
            ));
            return orderRepo.save(order);
        });

        int newlyGranted = 0;
        for (BookDoc book : purchasedBooks) {
            if (contentStorageService != null) {
                contentStorageService.ensureReadablePdfVersion(book, versionRepo);
            }
            if (!entitlementService.hasActiveEntitlement(userId, book.getId())) {
                EntitlementDoc entitlement = new EntitlementDoc();
                entitlement.setUserId(userId);
                entitlement.setBookId(book.getId());
                entitlement.setSourceOrderId(reviewOrder.getId());
                entitlement.setSourceType(SOURCE_TYPE);
                entitlement.setStatus("ACTIVE");
                entitlement.setGrantedAt(Instant.now());
                entitlementRepo.save(entitlement);
                newlyGranted++;
            }
        }

        if (newlyGranted > 0 && notificationService != null) {
            notificationService.recordInAppNotification(
                userId,
                "PURCHASE_CONFIRMED",
                "Purchased Books Unlocked (" + purchasedBooks.size() + " Editions)",
                "Your review library is ready with " + purchasedBooks.size() + " purchased pathology textbooks in My Library.",
                Map.of("actionRoute", "library", "orderNumber", reviewOrder.getOrderNumber())
            );
        }
    }

    private long resolveBookPriceMinor(BookDoc book) {
        if (book.getDiscountPriceMinor() != null && book.getDiscountPriceMinor() > 0) {
            return book.getDiscountPriceMinor();
        }
        return book.getPriceMinor();
    }
}
