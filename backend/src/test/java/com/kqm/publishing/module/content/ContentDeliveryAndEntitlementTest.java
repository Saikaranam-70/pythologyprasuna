package com.kqm.publishing.module.content;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.common.security.RateLimitService;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookContentVersionDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.ReadingProgressMongoRepository;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.books.service.BookCatalogService;
import com.kqm.publishing.module.content.controller.LibraryAndContentController;
import com.kqm.publishing.module.content.port.ObjectStoragePort;
import com.kqm.publishing.module.devices.service.DeviceService;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ContentDeliveryAndEntitlementTest {
    private EntitlementService entitlementService;
    private DeviceService deviceService;
    private BookContentVersionMongoRepository versionRepo;
    private ObjectStoragePort objectStorage;
    private AuditService auditService;
    private LibraryAndContentController controller;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setup() {
        entitlementService = mock(EntitlementService.class);
        deviceService = mock(DeviceService.class);
        versionRepo = mock(BookContentVersionMongoRepository.class);
        objectStorage = mock(ObjectStoragePort.class);
        auditService = mock(AuditService.class);

        AppProperties props = new AppProperties(
            new AppProperties.Brand("KNOWLEDGE OF QUANTUM MEDICINE", "pathologyprasunna.com", "JSS", "support@pathologyprasunna.com"),
            new AppProperties.Cors(List.of("http://localhost:3000")),
            new AppProperties.Security("0123456789abcdef0123456789abcdef0123456789abcdef", 900, 3600, 600, 60, 5, true),
            new AppProperties.Razorpay("k", "s", "w"),
            new AppProperties.Storage("minio", "http://localhost:9000", "ap-south-1", "", "", "pub", "priv", 300),
            new AppProperties.Notifications(false, "noreply@pathologyprasunna.com", false, false)
        );

        controller = new LibraryAndContentController(
            entitlementService,
            deviceService,
            mock(BookMongoRepository.class),
            versionRepo,
            mock(ReadingProgressMongoRepository.class),
            mock(BookCatalogService.class),
            objectStorage,
            new RateLimitService(mock(ObjectProvider.class)),
            auditService,
            props
        );
    }

    @Test
    void blocksUnentitledOrRevokedDeviceAndIssuesSignedUrlForActiveEntitledDevice() {
        var principal = new AuthenticatedPrincipal("user-1", "a@b.com", "CUSTOMER", "dev-1", List.of("ROLE_CUSTOMER"));
        HttpServletRequest http = mock(HttpServletRequest.class);
        when(http.getRemoteAddr()).thenReturn("127.0.0.1");

        // 1. No entitlement -> blocked
        when(entitlementService.hasActiveEntitlement("user-1", "book-1")).thenReturn(false);
        assertThrows(AppException.class, () -> controller.requestContentAccess(principal, "book-1", http));

        // 2. Entitled, but revoked/inactive device -> blocked
        when(entitlementService.hasActiveEntitlement("user-1", "book-1")).thenReturn(true);
        when(deviceService.isDeviceActiveForUser("user-1", "dev-1")).thenReturn(false);
        assertThrows(AppException.class, () -> controller.requestContentAccess(principal, "book-1", http));

        // 3. Entitled + active device + CLEAN content -> signed URL returned & audited
        when(deviceService.isDeviceActiveForUser("user-1", "dev-1")).thenReturn(true);
        BookContentVersionDoc ver = new BookContentVersionDoc();
        ver.setFormat("EPUB");
        ver.setObjectKey("books/book-1/v1.epub");
        ver.setMalwareScanStatus("CLEAN");
        ver.setSha256("abc123");
        when(versionRepo.findByBookIdAndActiveTrue("book-1")).thenReturn(Optional.of(ver));
        when(objectStorage.generatePrivateDownloadUrl(eq("books/book-1/v1.epub"), any(Duration.class)))
            .thenReturn("https://signed.example/books/book-1/v1.epub?exp=300");

        var res = controller.requestContentAccess(principal, "book-1", http);
        assertTrue(res.success());
        assertEquals("EPUB", res.data().format());
        assertEquals("https://signed.example/books/book-1/v1.epub?exp=300", res.data().signedUrl());
        verify(auditService, times(1)).record(eq("USER"), eq("user-1"), eq("127.0.0.1"), eq("CONTENT_ACCESSED"), eq("BOOK"), eq("book-1"), any());
    }

    @Test
    void signedSampleUsesServerEvenWithS3AndChecksDeviceAgain() throws Exception {
        var principal = new AuthenticatedPrincipal("demo", "demo@example.org", "CUSTOMER", "tablet", List.of());
        var http = new org.springframework.mock.web.MockHttpServletRequest();
        var version = new BookContentVersionDoc();
        String id = "jss-sample-general-pathology-cellular-injury";
        version.setBookId(id);
        version.setStorageProvider("bundled-sample");
        version.setObjectKey("samples/general-pathology-cellular-injury.pdf");
        version.setFormat("PDF");
        when(objectStorage.isExternalStorageConfigured()).thenReturn(true);
        when(versionRepo.findByBookIdAndActiveTrue(id)).thenReturn(Optional.of(version));
        when(entitlementService.hasActiveEntitlement("demo", id)).thenReturn(true);
        when(deviceService.isDeviceActiveForUser("demo", "tablet")).thenReturn(true);
        var token = controller.requestContentAccess(principal, id, http).data();
        var query = org.springframework.web.util.UriComponentsBuilder.fromUriString(token.signedUrl())
                .build().getQueryParams();
        long exp = Long.parseLong(query.getFirst("exp"));
        String sig = query.getFirst("sig");
        var body = controller.streamLocalDevContent(principal, id, exp, sig).getBody();
        try (var pdf = org.apache.pdfbox.Loader.loadPDF(body.getContentAsByteArray())) {
            assertEquals(4, pdf.getNumberOfPages());
        }
        verify(objectStorage, never()).generatePrivateDownloadUrl(any(), any());
        when(deviceService.isDeviceActiveForUser("demo", "tablet")).thenReturn(false);
        assertThrows(AppException.class, () -> controller.streamLocalDevContent(principal, id, exp, sig));
    }
}
