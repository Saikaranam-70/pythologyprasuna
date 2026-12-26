package com.kqm.publishing.module.orders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.OrderDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.PaymentDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.*;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import com.kqm.publishing.module.orders.service.OrderPaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GooglePlayVerificationTest {
    private BookMongoRepository bookRepo;
    private OrderMongoRepository orderRepo;
    private PaymentMongoRepository paymentRepo;
    private EntitlementService entitlementService;
    private OrderPaymentService service;

    @BeforeEach
    void setup() {
        bookRepo = mock(BookMongoRepository.class);
        orderRepo = mock(OrderMongoRepository.class);
        paymentRepo = mock(PaymentMongoRepository.class);
        entitlementService = mock(EntitlementService.class);

        AppProperties props = new AppProperties(
            new AppProperties.Brand("KNOWLEDGE OF QUANTUM MEDICINE", "pathologyprasunna.com", "JSS", "support@pathologyprasunna.com"),
            new AppProperties.Cors(List.of("http://localhost:3000")),
            new AppProperties.Security("0123456789abcdef0123456789abcdef0123456789abcdef", 900, 3600, 600, 60, 5, true),
            new AppProperties.Razorpay("", "", ""),
            new AppProperties.Storage("minio", "http://localhost:9000", "ap-south-1", "", "", "pub", "priv", 300),
            new AppProperties.Notifications(false, "noreply@pathologyprasunna.com", false, false),
            null,
            new AppProperties.GooglePlay("com.kqm.jss", "", true)
        );

        service = new OrderPaymentService(
            bookRepo,
            mock(CouponMongoRepository.class),
            orderRepo,
            paymentRepo,
            mock(PaymentWebhookEventMongoRepository.class),
            mock(UserMongoRepository.class),
            entitlementService,
            mock(NotificationService.class),
            mock(AuditService.class),
            props,
            new ObjectMapper()
        );
    }

    @Test
    void verifiesPlayPurchaseIdempotentlyAndBlocksCrossAccountTokenReplay() {
        BookDoc book = new BookDoc();
        book.setId("book-1");
        book.setSlug("clinical-hematology");
        book.setTitle("Clinical Hematology");
        book.setPriceMinor(94900);
        book.setStatus("PUBLISHED");
        book.setGooglePlayProductId("kqm_book_clinical_hematology");

        when(paymentRepo.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(bookRepo.findById("book-1")).thenReturn(Optional.of(book));
        when(bookRepo.findAllById(List.of("book-1"))).thenReturn(List.of(book));

        assertThrows(AppException.class, () ->
            service.verifyGooglePlayPurchase("user-1", "book-1", "wrong_sku", "tok_abc", "GPA.123", "com.kqm.jss")
        );

        var res = service.verifyGooglePlayPurchase(
            "user-1", "book-1", "kqm_book_clinical_hematology", "tok_valid_123", "GPA.100-1", "com.kqm.jss"
        );
        assertTrue(res.unlocked());
        assertFalse(res.pending());
        verify(entitlementService, times(1)).grantForPaidOrder(any(OrderDoc.class), eq("GOOGLE_PLAY_BILLING"));

        PaymentDoc existing = new PaymentDoc();
        existing.setUserId("user-1");
        existing.setOrderId("ord-gp-1");
        existing.setStatus("CAPTURED");
        OrderDoc existingOrder = new OrderDoc();
        existingOrder.setId("ord-gp-1");
        existingOrder.setOrderNumber("KQM-GP-99");
        when(paymentRepo.findByIdempotencyKey(any())).thenReturn(Optional.of(existing));
        when(orderRepo.findById("ord-gp-1")).thenReturn(Optional.of(existingOrder));

        assertThrows(AppException.class, () ->
            service.verifyGooglePlayPurchase("other-user", "book-1", "kqm_book_clinical_hematology", "tok_valid_123", "GPA.100-1", "com.kqm.jss")
        );

        var restored = service.verifyGooglePlayPurchase(
            "user-1", "book-1", "kqm_book_clinical_hematology", "tok_valid_123", "GPA.100-1", "com.kqm.jss"
        );
        assertTrue(restored.unlocked());
        assertEquals("KQM-GP-99", restored.orderNumber());
    }
}
