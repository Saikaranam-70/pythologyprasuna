package com.kqm.publishing.module.cms.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.infrastructure.persistence.mongo.document.WebsiteContentDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.WebsiteContentMongoRepository;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class CmsAndSupportController {
    private final WebsiteContentMongoRepository cmsRepo;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final AppProperties properties;

    public CmsAndSupportController(
        WebsiteContentMongoRepository cmsRepo,
        NotificationService notificationService,
        AuditService auditService,
        AppProperties properties
    ) {
        this.cmsRepo = cmsRepo;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.properties = properties;
    }

    public record NewsletterRequest(@NotBlank @Email String email) {}
    public record ContactRequest(@NotBlank String name, @NotBlank @Email String email, @NotBlank String subject, @NotBlank String message) {}

    @GetMapping("/cms/public/{sectionKey}")
    public ApiResponse<Object> getPublicSection(@PathVariable String sectionKey) {
        if ("COLLECTIONS".equals(sectionKey)) {
            return ApiResponse.ok(cmsRepo.findBySectionKey("COLLECTIONS")
                .map(c -> c.getContent().getOrDefault("items", List.of()))
                .orElse(List.of()));
        }
        return ApiResponse.ok(cmsRepo.findBySectionKey(sectionKey)
            .filter(WebsiteContentDoc::isPublished)
            .map(WebsiteContentDoc::getContent)
            .orElse(Map.of()));
    }

    @PostMapping("/newsletter/subscribe")
    public ApiResponse<Map<String, Boolean>> subscribe(@Valid @RequestBody NewsletterRequest req) {
        auditService.record("USER", req.email().toLowerCase(), "", "NEWSLETTER_SUBSCRIBE", "CMS", "NEWSLETTER", "Subscribed to release alerts");
        return ApiResponse.ok(Map.of("subscribed", true));
    }

    @PostMapping("/support/contact")
    public ApiResponse<Map<String, Boolean>> contact(@Valid @RequestBody ContactRequest req) {
        notificationService.sendEmail(
            "support",
            properties.brand().supportEmail(),
            "SUPPORT_INQUIRY",
            "[Website Contact] " + req.subject(),
            "From: " + req.name() + " (" + req.email() + ")\n\n" + req.message()
        );
        return ApiResponse.ok(Map.of("submitted", true));
    }
}
