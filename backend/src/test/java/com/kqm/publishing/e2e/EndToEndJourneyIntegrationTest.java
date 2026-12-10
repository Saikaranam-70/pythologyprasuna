package com.kqm.publishing.e2e;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.common.security.HmacUtil;
import com.kqm.publishing.common.security.JwtService;
import com.kqm.publishing.common.security.RateLimitService;
import com.kqm.publishing.infrastructure.persistence.mongo.document.*;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.*;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.auth.service.RefreshTokenStoreService;
import com.kqm.publishing.module.books.service.BookCatalogService;
import com.kqm.publishing.module.content.controller.LibraryAndContentController;
import com.kqm.publishing.module.content.port.ObjectStoragePort;
import com.kqm.publishing.module.devices.service.DeviceService;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import com.kqm.publishing.module.orders.service.OrderPaymentService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Verifies the complete commercial user journey end-to-end across publishing modules:
 * Server-quoted Checkout -> Order Creation -> Razorpay HMAC Verification -> Entitlement Grant ->
 * Library Retrieval -> Active Device #1 Binding & Signed Content Delivery ->
 * Device #2 Conflict -> Replacement Request -> Admin Approval & Token Revocation ->
 * New Device #2 Content Access -> Order Refund & Entitlement Revocation.
 */
class EndToEndJourneyIntegrationTest {

    @SuppressWarnings("unchecked")
    @Test
    void completePurchaseReadingDeviceReplacementAndRefundJourney() {
        Map<String, BookDoc> books = new ConcurrentHashMap<>();
        Map<String, OrderDoc> orders = new ConcurrentHashMap<>();
        Map<String, PaymentDoc> payments = new ConcurrentHashMap<>();
        Map<String, EntitlementDoc> entitlements = new ConcurrentHashMap<>();
        Map<String, DeviceRegistrationDoc> devices = new ConcurrentHashMap<>();
        Map<String, DeviceReplacementRequestDoc> replacementRequests = new ConcurrentHashMap<>();
        Map<String, ReadingProgressDoc> progressMap = new ConcurrentHashMap<>();

        BookDoc book = new BookDoc();
        book.setId("book-pathology-001");
        book.setSlug("foundations-of-pathology");
        book.setTitle("Foundations of Pathology");
        book.setStatus("PUBLISHED");
        book.setPriceMinor(149900);
        book.setCurrency("INR");
        book.setAuthorIds(List.of("author-siva"));
        book.setCategoryIds(List.of("cat-pathology"));
        books.put(book.getId(), book);

        BookContentVersionDoc contentVersion = new BookContentVersionDoc();
        contentVersion.setId("ver-1");
        contentVersion.setBookId(book.getId());
        contentVersion.setFormat("EPUB");
        contentVersion.setObjectKey("books/foundations-of-pathology/v1.epub");
        contentVersion.setActive(true);
        contentVersion.setMalwareScanStatus("CLEAN");
        contentVersion.setSha256("e2e-sha256");

        // Repositories backed by in-memory stores
        BookMongoRepository bookRepo = mock(BookMongoRepository.class);
        when(bookRepo.findAllById(any())).thenAnswer(inv -> {
            Iterable<String> ids = inv.getArgument(0);
            List<BookDoc> matched = new ArrayList<>();
            for (String id : ids) if (books.containsKey(id)) matched.add(books.get(id));
            return matched;
        });
        when(bookRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(books.get(inv.<String>getArgument(0))));

        OrderMongoRepository orderRepo = mock(OrderMongoRepository.class);
        when(orderRepo.save(any())).thenAnswer(inv -> {
            OrderDoc d = inv.getArgument(0);
            if (d.getId() == null) d.setId(UUID.randomUUID().toString());
            orders.put(d.getId(), d);
            return d;
        });
        when(orderRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(orders.get(inv.<String>getArgument(0))));

        PaymentMongoRepository paymentRepo = mock(PaymentMongoRepository.class);
        when(paymentRepo.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepo.save(any())).thenAnswer(inv -> {
            PaymentDoc p = inv.getArgument(0);
            if (p.getId() == null) p.setId(UUID.randomUUID().toString());
            payments.put(p.getId(), p);
            return p;
        });
        when(paymentRepo.findByOrderId(any())).thenAnswer(inv -> {
            String oid = inv.getArgument(0);
            return payments.values().stream().filter(p -> oid.equals(p.getOrderId())).findFirst();
        });
        when(paymentRepo.findByRazorpayOrderId(any())).thenAnswer(inv -> {
            String roid = inv.getArgument(0);
            return payments.values().stream().filter(p -> roid.equals(p.getRazorpayOrderId())).findFirst();
        });

        EntitlementMongoRepository entitlementRepo = mock(EntitlementMongoRepository.class);
        when(entitlementRepo.save(any())).thenAnswer(inv -> {
            EntitlementDoc e = inv.getArgument(0);
            if (e.getId() == null) e.setId(UUID.randomUUID().toString());
            entitlements.put(e.getId(), e);
            return e;
        });
        when(entitlementRepo.findByUserIdAndBookIdAndStatus(any(), any(), any())).thenAnswer(inv -> {
            String uid = inv.getArgument(0);
            String bid = inv.getArgument(1);
            String st = inv.getArgument(2);
            return entitlements.values().stream()
                .filter(e -> uid.equals(e.getUserId()) && bid.equals(e.getBookId()) && st.equals(e.getStatus()))
                .findFirst();
        });
        when(entitlementRepo.findByUserIdAndStatus(any(), any())).thenAnswer(inv -> {
            String uid = inv.getArgument(0);
            String st = inv.getArgument(1);
            return entitlements.values().stream()
                .filter(e -> uid.equals(e.getUserId()) && st.equals(e.getStatus()))
                .toList();
        });
        when(entitlementRepo.findBySourceOrderId(any())).thenAnswer(inv -> {
            String oid = inv.getArgument(0);
            return entitlements.values().stream().filter(e -> oid.equals(e.getSourceOrderId())).toList();
        });

        DeviceRegistrationMongoRepository deviceRepo = mock(DeviceRegistrationMongoRepository.class);
        when(deviceRepo.save(any())).thenAnswer(inv -> {
            DeviceRegistrationDoc d = inv.getArgument(0);
            if (d.getId() == null) d.setId(UUID.randomUUID().toString());
            devices.put(d.getId(), d);
            return d;
        });
        when(deviceRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(devices.get(inv.<String>getArgument(0))));
        when(deviceRepo.findByUserIdAndStatus(any(), any())).thenAnswer(inv -> {
            String uid = inv.getArgument(0);
            String st = inv.getArgument(1);
            return devices.values().stream()
                .filter(d -> uid.equals(d.getUserId()) && st.equals(d.getStatus()))
                .findFirst();
        });

        DeviceReplacementRequestMongoRepository replacementRepo = mock(DeviceReplacementRequestMongoRepository.class);
        when(replacementRepo.save(any())).thenAnswer(inv -> {
            DeviceReplacementRequestDoc r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID().toString());
            replacementRequests.put(r.getId(), r);
            return r;
        });
        when(replacementRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(replacementRequests.get(inv.<String>getArgument(0))));

        AppProperties props = new AppProperties(
            new AppProperties.Brand("KNOWLEDGE OF QUANTUM MEDICINE", "pathologyprasunna.com", "JSS", "support@pathologyprasunna.com"),
            new AppProperties.Cors(List.of("https://pathologyprasunna.com")),
            new AppProperties.Security("0123456789abcdef0123456789abcdef0123456789abcdef", 900, 3600, 600, 60, 5, true),
            new AppProperties.Razorpay("", "rzp_e2e_secret_0001", "rzp_e2e_webhook_secret"),
            new AppProperties.Storage("minio", "http://localhost:9000", "ap-south-1", "", "", "pub", "priv", 300),
            new AppProperties.Notifications(false, "noreply@pathologyprasunna.com", false, false)
        );

        AuditService audit = mock(AuditService.class);
        NotificationService notifications = mock(NotificationService.class);
        EntitlementService entitlementService = new EntitlementService(entitlementRepo);
        OrderPaymentService orderPaymentService = new OrderPaymentService(
            bookRepo, mock(CouponMongoRepository.class), orderRepo, paymentRepo,
            mock(PaymentWebhookEventMongoRepository.class), mock(UserMongoRepository.class),
            entitlementService, notifications, audit, props, new ObjectMapper()
        );

        RefreshTokenStoreService refreshStore = new RefreshTokenStoreService(mock(ObjectProvider.class), props);
        DeviceService deviceService = new DeviceService(
            deviceRepo, replacementRepo, mock(UserMongoRepository.class),
            refreshStore, new JwtService(props), notifications, audit
        );

        BookContentVersionMongoRepository versionRepo = mock(BookContentVersionMongoRepository.class);
        when(versionRepo.findByBookIdAndActiveTrue(book.getId())).thenReturn(Optional.of(contentVersion));

        ReadingProgressMongoRepository progressRepo = mock(ReadingProgressMongoRepository.class);
        when(progressRepo.findByUserIdAndBookId(any(), any())).thenAnswer(inv ->
            Optional.ofNullable(progressMap.get(inv.<String>getArgument(0) + ":" + inv.<String>getArgument(1))));

        ObjectStoragePort objectStorage = mock(ObjectStoragePort.class);
        when(objectStorage.generatePrivateDownloadUrl(eq(contentVersion.getObjectKey()), any(Duration.class)))
            .thenReturn("https://storage.pathologyprasunna.com/signed/v1.epub?token=short-lived");

        BookCatalogService catalogService = mock(BookCatalogService.class);
        when(catalogService.toDto(book)).thenReturn(new BookCatalogService.BookDto(
            book.getId(), book.getSlug(), book.getTitle(), null,
            List.of(), List.of(), "Knowledge of Quantum Medicine", null, "English", 320, null,
            "Verified Pathology reference", null, List.of(), List.of(), null, List.of(),
            149900, null, "INR", 0.0, 0, false, null, true, false, true, "EPUB", Map.of()
        ));

        LibraryAndContentController libraryController = new LibraryAndContentController(
            entitlementService, deviceService, bookRepo, versionRepo, progressRepo,
            catalogService, objectStorage, new RateLimitService(mock(ObjectProvider.class)), audit, props
        );

        String userId = "reader-101";
        String email = "student@pathology.edu";
        HttpServletRequest http = mock(HttpServletRequest.class);
        when(http.getRemoteAddr()).thenReturn("10.1.0.25");

        // 1. Website creates Razorpay order -> Verified server-side -> Entitlement granted
        var createdOrder = orderPaymentService.createOrderWithRazorpay(
            userId, List.of(book.getId()), null, Map.of("name", "Medical Student", "country", "India"), "idem-e2e-1"
        );
        String validSig = HmacUtil.hmacSha256Hex(createdOrder.razorpayOrderId() + "|pay_e2e_999", "rzp_e2e_secret_0001");
        assertTrue(orderPaymentService.verifyRazorpayPayment(userId, createdOrder.orderId(), createdOrder.razorpayOrderId(), "pay_e2e_999", validSig));
        assertTrue(entitlementService.hasActiveEntitlement(userId, book.getId()));

        // 2. Android JSS Device #1 binds & reads purchased library + gets signed content URL
        var dev1Reg = deviceService.registerOrVerifyDevice(
            userId, email, "android-secret-1", "ANDROID", "Samsung SM_A176B", "Android 15", "1.0.0", "VERIFIED", null, "10.1.0.25"
        );
        assertTrue(dev1Reg.activated());
        var dev1Principal = new AuthenticatedPrincipal(userId, email, "CUSTOMER", dev1Reg.deviceId(), List.of("ROLE_CUSTOMER"));
        assertEquals(1, libraryController.myLibrary(dev1Principal).data().size());
        var access1 = libraryController.requestContentAccess(dev1Principal, book.getId(), http);
        assertEquals("EPUB", access1.data().format());

        // 3. iOS JSS Device #2 attempts activation -> 1-device conflict detected
        var dev2Conflict = deviceService.registerOrVerifyDevice(
            userId, email, "ios-secret-2", "IOS", "Apple iPhone 16", "iOS 18", "1.0.0", "APP_ATTEST_VERIFIED", null, "10.1.0.26"
        );
        assertFalse(dev2Conflict.activated());
        assertTrue(dev2Conflict.conflictDetected());
        assertEquals("Samsung SM_A176B", dev2Conflict.existingDeviceModel());

        // 4. Customer submits replacement request -> Admin approves -> Device #1 revoked & blocked, Device #2 activated
        var replacementReq = deviceService.submitReplacementRequest(
            userId, "ios-secret-2", "IOS", "Apple iPhone 16", "Upgraded to new iPhone", "10.1.0.26"
        );
        var approved = deviceService.reviewReplacementRequest(replacementReq.getId(), "admin-1", "APPROVED", "Verified", "127.0.0.1");
        assertEquals("APPROVED", approved.getStatus());

        assertThrows(AppException.class, () -> libraryController.requestContentAccess(dev1Principal, book.getId(), http));
        var dev2Principal = new AuthenticatedPrincipal(userId, email, "CUSTOMER", approved.getRequestedDeviceId(), List.of("ROLE_CUSTOMER"));
        assertTrue(libraryController.requestContentAccess(dev2Principal, book.getId(), http).success());

        // 5. Order refund revokes entitlement and blocks even active Device #2
        orderPaymentService.issueAdminRefund(createdOrder.orderId(), "admin-1", "Customer refund requested");
        assertThrows(AppException.class, () -> libraryController.requestContentAccess(dev2Principal, book.getId(), http));
    }
}
