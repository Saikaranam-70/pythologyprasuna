package com.kqm.publishing.module.auth.service;

import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.EntitlementDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.EntitlementMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.content.service.SampleEdition;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Reusable demo credentials with ordinary library entitlements and no payment records. */
@Service
public class PlayReviewAccountService {
    private static final String SOURCE_TYPE = "PLAY_REVIEW_DEMO";

    private final UserMongoRepository userRepo;
    private final UserProfileMongoRepository profileRepo;
    private final BookMongoRepository bookRepo;
    private final BookContentVersionMongoRepository versionRepo;
    private final EntitlementMongoRepository entitlementRepo;
    private final EntitlementService entitlementService;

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
            UserDoc provisioned = ensureReviewerUser(email);
            ensureSamples(provisioned.getId());
            if (primary == null) {
                primary = provisioned;
            }
        }
        return primary;
    }

    public UserDoc ensureReviewerUser(String rawEmail) {
        if (!isReviewerEmail(rawEmail)) {
            throw new IllegalArgumentException("Unknown demo account");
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

        return user;
    }

    public void ensureSamples(String userId) {
        List<SampleEdition> editions = Arrays.stream(SampleEdition.values()).limit(Math.max(1, booksLimit)).toList();
        for (SampleEdition edition : editions) {
            edition.provision(bookRepo, versionRepo);
            if (!entitlementService.hasActiveEntitlement(userId, edition.id())) {
                EntitlementDoc grant = new EntitlementDoc();
                grant.setId(userId + ":" + edition.id());
                grant.setUserId(userId);
                grant.setBookId(edition.id());
                grant.setSourceType(SOURCE_TYPE);
                entitlementRepo.save(grant);
            }
        }
        // Retire only old automatic grants. Preserve all actual purchases.
        for (EntitlementDoc old : entitlementService.getUserActiveEntitlements(userId)) {
            if (("PLAY_REVIEW_PURCHASE".equals(old.getSourceType()) || SOURCE_TYPE.equals(old.getSourceType()))
                    && editions.stream().noneMatch(e -> e.id().equals(old.getBookId()))) {
                old.setStatus("REVOKED");
                old.setRevokedAt(Instant.now());
                old.setRevokedReason("Replaced with dedicated sample editions");
                entitlementRepo.save(old);
            }
        }
    }
}
