package com.kqm.publishing.module.users.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.audit.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserProfileMongoRepository profileRepo;
    private final AuditService auditService;
    private final com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository users;

    public UserController(UserProfileMongoRepository profileRepo, AuditService auditService,
        com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository users) {
        this.users = users;
        this.profileRepo = profileRepo;
        this.auditService = auditService;
    }

    public record UpdateProfileRequest(
        String fullName,
        String phone,
        String dateOfBirth,
        String contactEmail,
        String institutionOrRole,
        String country,
        String preferredLanguage,
        Map<String, Object> readingPreferences
    ) {}

    @GetMapping("/me")
    public ApiResponse<UserProfileDoc> getMe(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        UserProfileDoc profile = profileRepo.findByUserId(principal.userId()).orElseGet(() -> {
            UserProfileDoc created = new UserProfileDoc();
            created.setUserId(principal.userId());
            return profileRepo.save(created);
        });
        return ApiResponse.ok(profile);
    }

    @PatchMapping("/me")
    public ApiResponse<UserProfileDoc> updateMe(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestBody UpdateProfileRequest req
    ) {
        UserProfileDoc profile = profileRepo.findByUserId(principal.userId()).orElseGet(() -> {
            UserProfileDoc created = new UserProfileDoc();
            created.setUserId(principal.userId());
            return created;
        });
        if (req.fullName() != null) {
            profile.setFullName(req.fullName().trim());
            if (!req.fullName().isBlank()) profile.setProfileCompleted(true);
        }
        if (req.phone() != null) profile.setPhone(req.phone().trim());
        if (req.dateOfBirth() != null) profile.setDateOfBirth(req.dateOfBirth().trim());
        if (req.contactEmail() != null) profile.setContactEmail(req.contactEmail().trim());
        if (req.institutionOrRole() != null) profile.setInstitutionOrRole(req.institutionOrRole().trim());
        if (req.country() != null) profile.setCountry(req.country().trim());
        if (req.preferredLanguage() != null) profile.setPreferredLanguage(req.preferredLanguage());
        if (req.readingPreferences() != null) profile.setReadingPreferences(req.readingPreferences());
        profile.setUpdatedAt(Instant.now());
        return ApiResponse.ok(profileRepo.save(profile));
    }

    @PostMapping("/me/delete-request")
    public ApiResponse<Map<String, Object>> requestAccountDeletion(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestBody(required = false) Map<String, String> body,
        HttpServletRequest http
    ) {
        var account = users.findById(principal.userId())
            .orElseThrow(() -> com.kqm.publishing.common.exception.AppException.notFound("USER_NOT_FOUND", "Account unavailable."));
        if (account.getDeletionRequestedAt() == null) {
            account.setDeletionRequestedAt(Instant.now());
            users.save(account);
        }
        auditService.record(
            "USER",
            principal.userId(),
            http.getRemoteAddr(),
            "ACCOUNT_DELETION_REQUESTED",
            "USER",
            principal.userId(),
            "Deletion requested from authenticated reader"
        );
        return ApiResponse.ok(Map.of(
            "requested", true,
            "referenceId", "DEL-" + principal.userId().substring(0, Math.min(8, principal.userId().length())).toUpperCase(),
            "message", "Your account & data deletion request has been logged for compliance processing within 7 business days."
        ));
    }
}
