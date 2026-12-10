package com.kqm.publishing.infrastructure.persistence.mongo;

import com.kqm.publishing.common.security.HmacUtil;
import com.kqm.publishing.infrastructure.persistence.mongo.document.*;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Opt-in development/staging seeder (`SEED_SAMPLE_DATA=true`).
 * Generates valid multi-page PDF books and demo accounts for local/mobile QA testing.
 */
@Component
@Order(20)
@ConditionalOnProperty(name = "app.bootstrap.seed-sample-data", havingValue = "true", matchIfMissing = false)
public class DevSampleDataSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DevSampleDataSeeder.class);

    private final CategoryMongoRepository categoryRepo;
    private final AuthorMongoRepository authorRepo;
    private final BookMongoRepository bookRepo;
    private final BookContentVersionMongoRepository versionRepo;
    private final CouponMongoRepository couponRepo;
    private final UserMongoRepository userRepo;
    private final UserProfileMongoRepository profileRepo;
    private final OrderMongoRepository orderRepo;
    private final EntitlementMongoRepository entitlementRepo;
    private final AdminMongoRepository adminRepo;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.sample-customer-email:7095835048@jss.demo}")
    private String sampleCustomerEmail;

    @Value("${app.bootstrap.sample-admin-password:KqmAdmin@2026}")
    private String sampleAdminPassword;

    public DevSampleDataSeeder(
        CategoryMongoRepository categoryRepo,
        AuthorMongoRepository authorRepo,
        BookMongoRepository bookRepo,
        BookContentVersionMongoRepository versionRepo,
        CouponMongoRepository couponRepo,
        UserMongoRepository userRepo,
        UserProfileMongoRepository profileRepo,
        OrderMongoRepository orderRepo,
        EntitlementMongoRepository entitlementRepo,
        AdminMongoRepository adminRepo,
        PasswordEncoder passwordEncoder
    ) {
        this.categoryRepo = categoryRepo;
        this.authorRepo = authorRepo;
        this.bookRepo = bookRepo;
        this.versionRepo = versionRepo;
        this.couponRepo = couponRepo;
        this.userRepo = userRepo;
        this.profileRepo = profileRepo;
        this.orderRepo = orderRepo;
        this.entitlementRepo = entitlementRepo;
        this.adminRepo = adminRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        try {
            cleanupLegacySampleSlugs();
            String authorId = ensureAuthorId();
            Map<String, String> categories = seedCategories();
            List<BookDoc> books = seedPdfBooks(authorId, categories);
            seedCoupon();
            seedDemoReader(books, sampleCustomerEmail, "7095835048");
            seedSampleAdmin();
            log.info("DevSampleDataSeeder ready with {} PDF books for demo user 7095835048.", books.size());
        } catch (Exception ex) {
            log.warn("DevSampleDataSeeder encountered an error: {}", ex.getMessage());
        }
    }

    private void cleanupLegacySampleSlugs() {
        List.of(
            "sample-cellular-pathology-foundations",
            "sample-clinical-hematology-principles",
            "sample-academic-reference-compendium"
        ).forEach(slug -> bookRepo.findBySlug(slug).ifPresent(bookRepo::delete));
    }

    private String ensureAuthorId() {
        return authorRepo.findBySlug("dr-siva-kumar")
            .map(AuthorDoc::getId)
            .orElseGet(() -> {
                AuthorDoc doc = new AuthorDoc();
                doc.setSlug("dr-siva-kumar");
                doc.setName("Dr. Siva Kumar");
                doc.setQualifications("MBBS, MD (Pathology)");
                doc.setDesignation("Professor of Pathology");
                doc.setExperienceYears(14);
                doc.setPrimaryFounder(true);
                doc.setPortraitUrl("/images/doctor/dr-siva-kumar-800.jpg");
                return authorRepo.save(doc).getId();
            });
    }

    private Map<String, String> seedCategories() {
        String medEd = upsertCategory("medical-education", "Medical Education", "Core undergraduate and postgraduate medical study texts.", 1);
        String pathology = upsertCategory("pathology", "Pathology", "Cellular pathology, diagnostic morphology, and laboratory correlations.", 2);
        String clinical = upsertCategory("clinical-education", "Clinical Education", "Clinical laboratory interpretation and diagnostic frameworks.", 3);
        String reference = upsertCategory("reference-books", "Reference Books", "Concise revision manuals and practical bench handbooks.", 4);
        return Map.of(
            "medical-education", medEd,
            "pathology", pathology,
            "clinical-education", clinical,
            "reference-books", reference
        );
    }

    private String upsertCategory(String slug, String name, String desc, int order) {
        return categoryRepo.findBySlug(slug).map(CategoryDoc::getId).orElseGet(() -> {
            CategoryDoc c = new CategoryDoc();
            c.setSlug(slug);
            c.setName(name);
            c.setDescription(desc);
            c.setSeoDescription(desc);
            c.setDisplayOrder(order);
            c.setStatus("ACTIVE");
            return categoryRepo.save(c).getId();
        });
    }

    private List<BookDoc> seedPdfBooks(String authorId, Map<String, String> cats) throws Exception {
        BookDoc b1 = upsertPdfBook(
            "general-pathology-cellular-injury",
            "General Pathology: Cellular Injury & Adaptation",
            "Volume I — Core Mechanisms",
            authorId,
            List.of(cats.get("pathology"), cats.get("medical-education")),
            "978-93-00001-01-4",
            240,
            89900,
            69900L,
            true, true, true,
            "Structured study manual covering reversible and irreversible cellular injury, intracellular accumulations, hemodynamic disorders, and acute versus chronic inflammation.",
            "books/general-pathology-cellular-injury.pdf",
            List.of(
                new PageSeed("Chapter 1: Cellular Adaptation",
                    "Normal cellular homeostasis balances physiological demand against metabolic capacity. Under sustained stress, cells undergo hyperplasia, hypertrophy, atrophy, or metaplasia. Understanding reversible swelling versus mitochondrial permeability collapse establishes the foundation of diagnostic pathology."),
                new PageSeed("Chapter 2: Necrosis & Apoptosis",
                    "Coagulative necrosis preserves tissue architecture following ischemic infarction in solid organs except the brain, where liquefactive necrosis predominates. Caspase-mediated apoptosis removes damaged cells cleanly without triggering an exudative inflammatory cascade."),
                new PageSeed("Chapter 3: Acute Inflammation",
                    "Vascular changes begin with transient arteriolar vasoconstriction followed by histamine-mediated vasodilation and endothelial junctional widening. Margination, rolling via selectins, firm integrin adhesion, and transmigration guide neutrophils toward chemotactic gradients."),
                new PageSeed("Chapter 4: Chronic Repair & Fibrosis",
                    "Macrophages orchestrate persistent tissue remodeling through balanced M1 antimicrobial clearance and M2 growth-factor secretion, driving angiogenesis, myofibroblast collagen synthesis, and functional scar maturation.")
            )
        );

        BookDoc b2 = upsertPdfBook(
            "clinical-hematology-marrow-atlas",
            "Clinical Hematology & Marrow Correlation",
            "Red Cell, Leukocyte & Hemostasis Guide",
            authorId,
            List.of(cats.get("clinical-education"), cats.get("pathology")),
            "978-93-00001-02-1",
            310,
            119900,
            94900L,
            true, false, true,
            "Practical reference integrating peripheral smear morphology, reticulocyte production indices, bone marrow aspirate interpretation, and coagulation cascade evaluation.",
            "books/clinical-hematology-marrow-atlas.pdf",
            List.of(
                new PageSeed("Chapter 1: Microcytic & Macrocytic Anemias",
                    "Mean corpuscular volume and red cell distribution width distinguish iron deficiency, thalassemia trait, and anemia of chronic inflammation. Reticulocyte production index separates marrow hypoproliferation from peripheral hemolysis."),
                new PageSeed("Chapter 2: Leukocyte Disorders",
                    "Systematic smear examination evaluates nuclear segmentation, toxic granulation, blast chromatin texture, and Auer rods alongside immunophenotyping panels for accurate lineage classification."),
                new PageSeed("Chapter 3: Coagulation & Platelets",
                    "Primary hemostasis tests platelet count and vWF adhesion, while PT/INR and aPTT localize extrinsic, intrinsic, and common pathway factor deficiencies.")
            )
        );

        BookDoc b3 = upsertPdfBook(
            "systemic-histopathology-manual",
            "Systemic Histopathology Practical Manual",
            "Organ-Based Diagnostic Criteria",
            authorId,
            List.of(cats.get("pathology"), cats.get("reference-books")),
            "978-93-00001-03-8",
            280,
            99900,
            79900L,
            false, true, false,
            "Benchtop review of cardiovascular, pulmonary, hepatobiliary, renal, and endocrine biopsy specimens with gross and microscopic teaching points.",
            "books/systemic-histopathology-manual.pdf",
            List.of(
                new PageSeed("Chapter 1: Cardiovascular & Pulmonary Specimens",
                    "Histologic grading of myocardial infarction evolution correlates neutrophil infiltration at 24 hours with granulation tissue at day 10 and dense collagen scarring by week 6."),
                new PageSeed("Chapter 2: Renal & Hepatic Patterns",
                    "Glomerular light microscopy, immunofluorescence, and electron microscopy distinguish minimal change disease, membranous nephropathy, and focal segmental glomerulosclerosis.")
            )
        );

        BookDoc b4 = upsertPdfBook(
            "diagnostic-cytopathology-handbook",
            "Diagnostic Cytopathology Handbook",
            "Exfoliative & FNAC Evaluation",
            authorId,
            List.of(cats.get("reference-books"), cats.get("clinical-education")),
            "978-93-00001-04-5",
            220,
            89900,
            null,
            false, false, true,
            "Focused reference on smear preparation, Romanowsky and Papanicolaou staining characteristics, thyroid Bethesda categories, and lymph node FNAC interpretation.",
            "books/diagnostic-cytopathology-handbook.pdf",
            List.of(
                new PageSeed("Chapter 1: Cytologic Staining & Artifacts",
                    "Air-dried Giemsa smears emphasize cytoplasmic granules and stromal metachromasia, while alcohol-fixed Papanicolaou smears preserve crisp chromatin detail and nucleoli."),
                new PageSeed("Chapter 2: Lymph Node & Thyroid FNAC",
                    "Uniform follicular sheets with colloid background point toward benign nodules, whereas nuclear grooves, intranuclear pseudoinclusions, and papillary architecture support targeted diagnosis.")
            )
        );

        return List.of(b1, b2, b3, b4);
    }

    private record PageSeed(String heading, String body) {}

    private BookDoc upsertPdfBook(
        String slug,
        String title,
        String subtitle,
        String authorId,
        List<String> categoryIds,
        String isbn,
        int pageCount,
        long priceMinor,
        Long discountPriceMinor,
        boolean featured,
        boolean bestseller,
        boolean newRelease,
        String synopsis,
        String pdfObjectKey,
        List<PageSeed> pages
    ) throws Exception {
        byte[] pdfBytes = buildValidPdfBytes(title, "Dr. Siva Kumar, MBBS, MD (Pathology)", pages);
        Path pdfFile = Path.of("local-dev-storage").resolve(pdfObjectKey).toAbsolutePath().normalize();
        Files.createDirectories(pdfFile.getParent());
        Files.write(pdfFile, pdfBytes);

        BookDoc book = bookRepo.findBySlug(slug).orElseGet(BookDoc::new);
        book.setSlug(slug);
        book.setTitle(title);
        book.setSubtitle(subtitle);
        book.setAuthorIds(List.of(authorId));
        book.setCategoryIds(categoryIds);
        book.setPublisher("Knowledge of Quantum Medicine");
        book.setIsbn(isbn);
        book.setLanguage("English");
        book.setPageCount(pages.size());
        book.setPublicationDate("2026-12-01");
        book.setSynopsis(synopsis);
        book.setHighlights(List.of(
            "PDF format optimized for JSS mobile reading",
            "Includes " + pages.size() + " structured study chapters",
            "Supports bookmarks, personal notes, and progress sync"
        ));
        book.setTags(List.of("Pathology", "Medical Education", "PDF"));
        book.setPriceMinor(priceMinor);
        book.setDiscountPriceMinor(discountPriceMinor);
        book.setCurrency("INR");
        book.setStatus("PUBLISHED");
        book.setPreviewEnabled(true);
        book.setPreviewPagesCount(2);
        book.setFeatured(featured);
        book.setBestseller(bestseller);
        book.setNewRelease(newRelease);
        book.setFormat("PDF");
        book.setCoverUrl(null);
        book.setUpdatedAt(Instant.now());
        bookRepo.save(book);

        BookContentVersionDoc ver = versionRepo.findByBookIdAndActiveTrue(book.getId())
            .orElseGet(BookContentVersionDoc::new);
        ver.setBookId(book.getId());
        ver.setVersionNumber(1);
        ver.setFormat("PDF");
        ver.setStorageProvider("local-dev");
        ver.setPrivateBucket("local-dev-storage");
        ver.setObjectKey(pdfObjectKey);
        ver.setSizeBytes(pdfBytes.length);
        ver.setSha256(HmacUtil.sha256Hex(new String(pdfBytes, StandardCharsets.ISO_8859_1)));
        ver.setPageCount(pages.size());
        ver.setMalwareScanStatus("CLEAN");
        ver.setActive(true);
        versionRepo.save(ver);

        book.setActiveContentVersionId(ver.getId());
        return bookRepo.save(book);
    }

    private void seedCoupon() {
        if (couponRepo.findByCodeIgnoreCase("QUANTUM10").isEmpty()) {
            CouponDoc c = new CouponDoc();
            c.setCode("QUANTUM10");
            c.setDiscountType("PERCENTAGE");
            c.setDiscountValue(10);
            c.setMaxDiscountMinor(20000L);
            c.setMinOrderMinor(50000L);
            c.setValidFrom(Instant.now().minus(1, ChronoUnit.DAYS));
            c.setValidUntil(Instant.now().plus(365, ChronoUnit.DAYS));
            c.setUsageLimitTotal(500);
            c.setStatus("ACTIVE");
            couponRepo.save(c);
        }
    }

    private void seedDemoReader(List<BookDoc> books, String emailRaw, String phoneNumber) {
        String email = emailRaw.trim().toLowerCase();
        UserDoc user = userRepo.findByEmailIgnoreCase(email).orElseGet(() -> {
            UserDoc u = new UserDoc();
            u.setEmail(email);
            return userRepo.save(u);
        });

        UserProfileDoc profile = profileRepo.findByUserId(user.getId()).orElseGet(UserProfileDoc::new);
        profile.setUserId(user.getId());
        profile.setFullName("Demo Reader (" + phoneNumber + ")");
        profile.setPhone(phoneNumber);
        profile.setCountry("India");
        profileRepo.save(profile);

        if (books.size() >= 2) {
            String orderNumber = "KQM-DEMO-" + phoneNumber;
            String orderId = orderRepo.findByOrderNumber(orderNumber)
                .map(OrderDoc::getId)
                .orElseGet(() -> {
                    OrderDoc o = new OrderDoc();
                    o.setOrderNumber(orderNumber);
                    o.setUserId(user.getId());
                    o.setItems(List.of(
                        new OrderDoc.OrderLineItem(books.get(0).getId(), books.get(0).getTitle(), 69900, 0, 0, 69900),
                        new OrderDoc.OrderLineItem(books.get(1).getId(), books.get(1).getTitle(), 94900, 0, 0, 94900)
                    ));
                    o.setSubtotalMinor(164800);
                    o.setGrandTotalMinor(164800);
                    o.setCurrency("INR");
                    o.setStatus("PAID");
                    o.setInvoiceNumber("INV-DEMO-" + phoneNumber);
                    return orderRepo.save(o).getId();
                });

            // Unlock first 2 PDF books; leave books 3 & 4 for testing live in-app purchase
            for (int i = 0; i < 2; i++) {
                String bookId = books.get(i).getId();
                if (entitlementRepo.findByUserIdAndBookIdAndStatus(user.getId(), bookId, "ACTIVE").isEmpty()) {
                    EntitlementDoc ent = new EntitlementDoc();
                    ent.setUserId(user.getId());
                    ent.setBookId(bookId);
                    ent.setSourceOrderId(orderId);
                    ent.setSourceType("DEMO_READER_SEED");
                    ent.setStatus("ACTIVE");
                    ent.setGrantedAt(Instant.now());
                    entitlementRepo.save(ent);
                }
            }
        }
    }

    private void seedSampleAdmin() {
        String adminEmail = "admin@pathologyprasunna.com";
        if (adminRepo.findByEmailIgnoreCase(adminEmail).isEmpty()) {
            AdminDoc admin = new AdminDoc();
            admin.setEmail(adminEmail);
            admin.setFullName("Dr. Siva Kumar (Admin)");
            admin.setPasswordHash(passwordEncoder.encode(sampleAdminPassword));
            admin.setRoleCodes(List.of("SUPER_ADMIN"));
            admin.setMfaEnabled(false);
            admin.setStatus("ACTIVE");
            adminRepo.save(admin);
        }
    }

    /**
     * Generates a valid, self-contained multi-page PDF 1.4 binary without external dependencies
     * so native Android `PdfRenderer` and iOS `PDFKit` render sharp vector text pages.
     */
    private byte[] buildValidPdfBytes(String bookTitle, String authorLine, List<PageSeed> pages) throws Exception {
        int pageCount = pages.size();
        // Object layout:
        // 1: Catalog, 2: Pages, 3: Font Regular (/F1), 4: Font Bold (/F2),
        // then pairs per page: pageObj (5 + 2*i) and contentStreamObj (6 + 2*i)
        int totalObjects = 4 + pageCount * 2;
        List<byte[]> objects = new ArrayList<>();

        objects.add("<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.US_ASCII));

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageCount; i++) {
            kids.append(5 + i * 2).append(" 0 R ");
        }
        objects.add(("<< /Type /Pages /Kids [ " + kids + "] /Count " + pageCount + " >>").getBytes(StandardCharsets.US_ASCII));
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>".getBytes(StandardCharsets.US_ASCII));
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>".getBytes(StandardCharsets.US_ASCII));

        for (int i = 0; i < pageCount; i++) {
            int pageObjNum = 5 + i * 2;
            int contentObjNum = pageObjNum + 1;
            objects.add((
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] " +
                "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> " +
                "/Contents " + contentObjNum + " 0 R >>"
            ).getBytes(StandardCharsets.US_ASCII));

            PageSeed p = pages.get(i);
            StringBuilder stream = new StringBuilder();
            stream.append("BT\n");
            // Header bar text
            stream.append("/F2 10 Tf 0.55 0.11 0.09 rg 56 790 Td (KNOWLEDGE OF QUANTUM MEDICINE  |  JSS) Tj\n");
            stream.append("/F1 10 Tf 0.40 0.42 0.48 rg 0 -18 Td (").append(pdfEsc(bookTitle + "  —  " + authorLine)).append(") Tj\n");
            // Chapter heading
            stream.append("/F2 18 Tf 0.07 0.11 0.19 rg 0 -46 Td (").append(pdfEsc(p.heading())).append(") Tj\n");
            // Body lines
            stream.append("/F1 12 Tf 0.15 0.18 0.24 rg 0 -30 Td 20 TL\n");
            String expandedBody = p.body() + "\n\n" + p.body();
            for (String paragraph : expandedBody.split("\n\n")) {
                for (String wrapped : wrapLines(paragraph, 74)) {
                    stream.append("(").append(pdfEsc(wrapped)).append(") Tj T*\n");
                }
                stream.append("T*\n");
            }
            stream.append("ET\n");
            stream.append("BT /F1 10 Tf 0.45 0.45 0.45 rg 56 44 Td (Page ").append(i + 1).append(" of ").append(pageCount).append(") Tj ET\n");

            byte[] streamBytes = stream.toString().getBytes(StandardCharsets.US_ASCII);
            String header = "<< /Length " + streamBytes.length + " >>\nstream\n";
            String footer = "\nendstream";
            ByteArrayOutputStream objStream = new ByteArrayOutputStream();
            objStream.write(header.getBytes(StandardCharsets.US_ASCII));
            objStream.write(streamBytes);
            objStream.write(footer.getBytes(StandardCharsets.US_ASCII));
            objects.add(objStream.toByteArray());
        }

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
        List<Integer> offsets = new ArrayList<>();
        for (int idx = 0; idx < totalObjects; idx++) {
            offsets.add(pdf.size());
            pdf.write(((idx + 1) + " 0 obj\n").getBytes(StandardCharsets.US_ASCII));
            pdf.write(objects.get(idx));
            pdf.write("\nendobj\n".getBytes(StandardCharsets.US_ASCII));
        }
        int xrefOffset = pdf.size();
        pdf.write(("xref\n0 " + (totalObjects + 1) + "\n").getBytes(StandardCharsets.US_ASCII));
        pdf.write("0000000000 65535 f \n".getBytes(StandardCharsets.US_ASCII));
        for (int offset : offsets) {
            pdf.write(String.format("%010d 00000 n \n", offset).getBytes(StandardCharsets.US_ASCII));
        }
        pdf.write(("trailer\n<< /Size " + (totalObjects + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n")
            .getBytes(StandardCharsets.US_ASCII));
        return pdf.toByteArray();
    }

    private List<String> wrapLines(String text, int maxChars) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (current.length() + word.length() + 1 > maxChars && current.length() > 0) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                if (current.length() > 0) current.append(' ');
                current.append(word);
            }
        }
        if (current.length() > 0) lines.add(current.toString());
        return lines;
    }

    private String pdfEsc(String input) {
        return input
            .replace("—", "-")
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .replaceAll("[^\\x20-\\x7E]", " ");
    }
}
