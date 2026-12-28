package com.kqm.publishing.infrastructure.persistence.mongo;

import com.kqm.publishing.infrastructure.persistence.mongo.document.AdminDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.AuthorDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.RoleDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.AdminMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.AuthorMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.RoleMongoRepository;
import com.kqm.publishing.module.auth.service.PlayReviewAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "app.bootstrap.seed-enabled", havingValue = "true", matchIfMissing = true)
public class BootstrapDataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(BootstrapDataInitializer.class);

    private final RoleMongoRepository roleRepo;
    private final AuthorMongoRepository authorRepo;
    private final AdminMongoRepository adminRepo;
    private final PlayReviewAccountService playReviewAccountService;

    @Value("${app.security.admin-email:pathologyprasuna@gmail.com}")
    private String primaryAdminEmail = "pathologyprasuna@gmail.com";

    public BootstrapDataInitializer(
        RoleMongoRepository roleRepo,
        AuthorMongoRepository authorRepo,
        AdminMongoRepository adminRepo,
        ObjectProvider<PlayReviewAccountService> playReviewProvider
    ) {
        this.roleRepo = roleRepo;
        this.authorRepo = authorRepo;
        this.adminRepo = adminRepo;
        this.playReviewAccountService = playReviewProvider.getIfAvailable();
    }

    @Override
    public void run(String... args) {
        try {
            seedRoles();
            seedPrimaryAuthor();
            seedPrimaryAdmin();
            if (playReviewAccountService != null) {
                playReviewAccountService.ensureReviewerUserAndEntitlements();
            }
        } catch (Exception ex) {
            log.warn("Bootstrap seed skipped (MongoDB may not be running locally): {}", ex.getMessage());
        }
    }

    private void seedRoles() {
        Map<String, List<String>> roleDefinitions = Map.of(
            "SUPER_ADMIN", List.of("*"),
            "ADMINISTRATOR", List.of("BOOKS_ALL", "AUTHORS_ALL", "CATEGORIES_ALL", "ORDERS_ALL", "DEVICES_ALL", "REVIEWS_ALL", "CMS_ALL", "CUSTOMERS_ALL"),
            "BOOK_MANAGER", List.of("BOOKS_READ", "BOOKS_WRITE", "BOOKS_PUBLISH", "AUTHORS_WRITE", "CATEGORIES_WRITE"),
            "CONTENT_MANAGER", List.of("CMS_READ", "CMS_WRITE", "CATEGORIES_WRITE"),
            "ORDER_MANAGER", List.of("ORDERS_READ", "ORDERS_WRITE"),
            "CUSTOMER_SUPPORT", List.of("CUSTOMERS_READ", "DEVICES_REVIEW", "REVIEWS_MODERATE"),
            "FINANCE_MANAGER", List.of("ORDERS_READ", "PAYMENTS_RECONCILE", "PAYMENTS_REFUND", "ANALYTICS_READ"),
            "READ_ONLY_ANALYST", List.of("ANALYTICS_READ", "BOOKS_READ", "ORDERS_READ")
        );

        roleDefinitions.forEach((code, perms) -> {
            if (roleRepo.findByCode(code).isEmpty()) {
                RoleDoc role = new RoleDoc();
                role.setCode(code);
                role.setName(code.replace('_', ' '));
                role.setPermissionCodes(perms);
                roleRepo.save(role);
            }
        });
    }

    private void seedPrimaryAuthor() {
        if (authorRepo.findBySlug("dr-siva-kumar").isEmpty()) {
            AuthorDoc doc = new AuthorDoc();
            doc.setSlug("dr-siva-kumar");
            doc.setName("Dr. Siva Kumar");
            doc.setQualifications("MBBS, MD (Pathology)");
            doc.setDesignation("Professor of Pathology");
            doc.setExperienceYears(14);
            doc.setPrimaryFounder(true);
            doc.setPortraitUrl("/images/doctor/dr-siva-kumar-800.jpg");
            authorRepo.save(doc);
        }
    }

    private void seedPrimaryAdmin() {
        String email = primaryAdminEmail.trim().toLowerCase();
        if (adminRepo.findByEmailIgnoreCase(email).isEmpty()) {
            AdminDoc admin = new AdminDoc();
            admin.setEmail(email);
            admin.setFullName("Dr. Siva Kumar (Admin)");
            admin.setRoleCodes(List.of("SUPER_ADMIN"));
            admin.setMfaEnabled(false);
            admin.setStatus("ACTIVE");
            adminRepo.save(admin);
        }
    }
}
