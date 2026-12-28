package com.kqm.publishing.module.auth.service;

import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.EntitlementDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.EntitlementMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Manages a dedicated demo account for Google Play Console app-access review:
 * accepts a configured static 6-digit OTP without external email delivery,
 * ensures a completed profile, and grants sample published books in My Library.
 */
@Service
public class PlayReviewAccountService {
    private static final String SOURCE_ORDER_ID = "PLAY-REVIEW-SEED";
    private static final String SOURCE_TYPE = "PLAY_REVIEW_DEMO";

    private final UserMongoRepository userRepo;
    private final UserProfileMongoRepository profileRepo;
    private final BookMongoRepository bookRepo;
    private final BookContentVersionMongoRepository versionRepo;
    private final EntitlementMongoRepository entitlementRepo;
    private final EntitlementService entitlementService;

    @Value("${app.play-review.enabled:true}")
    private boolean enabled = true;

    @Value("${app.play-review.email:reviewer@pathologyprasuna.com}")
    private String reviewerEmail = "reviewer@pathologyprasuna.com";

    @Value("${app.play-review.otp:482910}")
    private String reviewerOtp = "482910";

    @Value("${app.play-review.books-limit:3}")
    private int booksLimit = 3;

    public PlayReviewAccountService(
        UserMongoRepository userRepo,
        UserProfileMongoRepository profileRepo,
        BookMongoRepository bookRepo,
        BookContentVersionMongoRepository versionRepo,
        EntitlementMongoRepository entitlementRepo,
        EntitlementService entitlementService
    ) {
        this.userRepo = userRepo;
        this.profileRepo = profileRepo;
        this.bookRepo = bookRepo;
        this.versionRepo = versionRepo;
        this.entitlementRepo = entitlementRepo;
        this.entitlementService = entitlementService;
    }

    public boolean isReviewerEmail(String rawEmail) {
        if (!enabled || rawEmail == null || reviewerEmail == null || reviewerEmail.isBlank()) {
            return false;
        }
        return rawEmail.trim().toLowerCase(Locale.ROOT)
            .equals(reviewerEmail.trim().toLowerCase(Locale.ROOT));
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
        if (!enabled || reviewerEmail == null || reviewerEmail.isBlank()) {
            return null;
        }
        String normalizedEmail = reviewerEmail.trim().toLowerCase(Locale.ROOT);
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

        seedSampleBooks(userId);
        return user;
    }

    private void seedSampleBooks(String userId) {
        int limit = Math.max(1, booksLimit);
        List<BookDoc> published = bookRepo.findByStatus("PUBLISHED");
        if (published == null || published.isEmpty()) {
            return;
        }

        // Prioritize published books that have active digital content uploaded so reviewer can open & read immediately
        List<BookDoc> prioritized = published.stream()
            .sorted(Comparator.comparingInt((BookDoc b) ->
                versionRepo.findByBookIdAndActiveTrue(b.getId()).isPresent() ? 0 : 1))
            .limit(limit)
            .toList();

        for (BookDoc book : prioritized) {
            if (!entitlementService.hasActiveEntitlement(userId, book.getId())) {
                EntitlementDoc entitlement = new EntitlementDoc();
                entitlement.setUserId(userId);
                entitlement.setBookId(book.getId());
                entitlement.setSourceOrderId(SOURCE_ORDER_ID);
                entitlement.setSourceType(SOURCE_TYPE);
                entitlement.setStatus("ACTIVE");
                entitlement.setGrantedAt(Instant.now());
                entitlementRepo.save(entitlement);
            }
        }
    }
}
