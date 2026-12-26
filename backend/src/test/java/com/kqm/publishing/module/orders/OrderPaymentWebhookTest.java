package com.kqm.publishing.module.orders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.HmacUtil;
import com.kqm.publishing.infrastructure.persistence.mongo.document.*;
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

class OrderPaymentWebhookTest {
    private BookMongoRepository bookRepo;
    private CouponMongoRepository couponRepo;
    private OrderMongoRepository orderRepo;
    private PaymentMongoRepository paymentRepo;
    private PaymentWebhookEventMongoRepository webhookRepo;
    private UserMongoRepository userRepo;
    private EntitlementService entitlementService;
    private OrderPaymentService service;

    @BeforeEach
    void setup() {
        bookRepo = mock(BookMongoRepository.class);
        couponRepo = mock(CouponMongoRepository.class);
        orderRepo = mock(OrderMongoRepository.class);
        paymentRepo = mock(PaymentMongoRepository.class);
        webhookRepo = mock(PaymentWebhookEventMongoRepository.class);
        userRepo = mock(UserMongoRepository.class);
        entitlementService = mock(EntitlementService.class);

        AppProperties props = new AppProperties(
            new AppProperties.Brand("KNOWLEDGE OF QUANTUM MEDICINE", "pathologyprasunna.com", "JSS", "support@pathologyprasunna.com"),
            new AppProperties.Cors(List.of("http://localhost:3000")),
            new AppProperties.Security("0123456789abcdef0123456789abcdef0123456789abcdef", 900, 3600, 600, 60, 5, true),
            new AppProperties.Razorpay("rzp_test_key", "rzp_test_secret", "rzp_webhook_secret"),
            new AppProperties.Storage("minio", "http://localhost:9000", "ap-south-1", "", "", "pub", "priv", 300),
            new AppProperties.Notifications(false, "noreply@pathologyprasunna.com", false, false)
        );

        service = new OrderPaymentService(
            bookRepo, couponRepo, orderRepo, paymentRepo, webhookRepo, userRepo,
            entitlementService, mock(NotificationService.class), mock(AuditService.class),
            props, new ObjectMapper()
        );
    }

    @Test
    void verifiesRazorpaySignatureAndRejectsTamperedSignature() {
        OrderDoc order = new OrderDoc();
        order.setId("ord-1");
        order.setOrderNumber("KQM-1001");
        order.setUserId("user-1");
        order.setItems(List.of(new OrderDoc.OrderLineItem("book-1", "Pathology Vol 1", 99900, 0, 0, 99900)));

        PaymentDoc payment = new PaymentDoc();
        payment.setOrderId("ord-1");
        payment.setUserId("user-1");
        payment.setRazorpayOrderId("order_rzp_123");

        when(orderRepo.findById("ord-1")).thenReturn(Optional.of(order));
        when(paymentRepo.findByRazorpayOrderId("order_rzp_123")).thenReturn(Optional.of(payment));
        when(userRepo.findById("user-1")).thenReturn(Optional.empty());

        // Tampered signature must fail and NOT grant entitlement
        assertThrows(AppException.class, () ->
            service.verifyRazorpayPayment("user-1", "ord-1", "order_rzp_123", "pay_rzp_456", "bad_sig")
        );
        verify(entitlementService, never()).grantForPaidOrder(any());

        // Valid HMAC-SHA256 signature must confirm order and grant entitlement
        String validSig = HmacUtil.hmacSha256Hex("order_rzp_123|pay_rzp_456", "rzp_test_secret");
        assertTrue(service.verifyRazorpayPayment("user-1", "ord-1", "order_rzp_123", "pay_rzp_456", validSig));
        assertEquals("PAID", order.getStatus());
        verify(entitlementService, times(1)).grantForPaidOrder(order);
    }

    @Test
    void webhookEnforcesSignatureAndDeduplicatesEvents() {
        String rawBody = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_1\",\"order_id\":\"order_rzp_1\"}}}}";
        String validSig = HmacUtil.hmacSha256Hex(rawBody, "rzp_webhook_secret");

        // Invalid signature rejected
        assertThrows(AppException.class, () -> service.handleRazorpayWebhook(rawBody, "invalid", "evt-1"));

        // First valid delivery processes
        when(webhookRepo.findByEventId("evt-1")).thenReturn(Optional.empty());
        assertEquals("PROCESSED", service.handleRazorpayWebhook(rawBody, validSig, "evt-1"));

        // Duplicate delivery is ignored idempotently
        when(webhookRepo.findByEventId("evt-1")).thenReturn(Optional.of(new PaymentWebhookEventDoc()));
        assertEquals("IGNORED_DUPLICATE", service.handleRazorpayWebhook(rawBody, validSig, "evt-1"));
    }

    @Test
    void testGatewayRejectsWhenLiveSecretSetAndGrantsEntitlementOnlyOnSuccess() {
        OrderDoc order = new OrderDoc();
        order.setId("ord-test-gw");
        order.setOrderNumber("KQM-TEST-9");
        order.setUserId("user-1");
        order.setStatus("PAYMENT_PENDING");
        order.setItems(List.of(new OrderDoc.OrderLineItem("book-1", "Pathology", 79900, 0, 0, 79900)));

        PaymentDoc payment = new PaymentDoc();
        payment.setOrderId("ord-test-gw");
        payment.setUserId("user-1");
        payment.setStatus("INITIATED");

        when(orderRepo.findById("ord-test-gw")).thenReturn(Optional.of(order));
        when(paymentRepo.findByOrderId("ord-test-gw")).thenReturn(Optional.of(payment));
        when(userRepo.findById("user-1")).thenReturn(Optional.empty());

        // Blocked while rzp_test_secret is configured
        assertThrows(AppException.class, () -> service.completeTestGatewayPayment("user-1", "ord-test-gw", "UPI", "SUCCESS"));

        // Re-instantiate in sandbox-no-secret mode
        AppProperties sandboxProps = new AppProperties(
            new AppProperties.Brand("KNOWLEDGE OF QUANTUM MEDICINE", "pathologyprasunna.com", "JSS", "support@pathologyprasunna.com"),
            new AppProperties.Cors(List.of("http://localhost:3000")),
            new AppProperties.Security("0123456789abcdef0123456789abcdef0123456789abcdef", 900, 3600, 600, 60, 5, true),
            new AppProperties.Razorpay("", "", ""),
            new AppProperties.Storage("minio", "http://localhost:9000", "ap-south-1", "", "", "pub", "priv", 300),
            new AppProperties.Notifications(false, "noreply@pathologyprasunna.com", false, false)
        );
        OrderPaymentService sandboxSvc = new OrderPaymentService(
            bookRepo, couponRepo, orderRepo, paymentRepo, webhookRepo, userRepo,
            entitlementService, mock(NotificationService.class), mock(AuditService.class),
            sandboxProps, new ObjectMapper()
        );

        var failed = sandboxSvc.completeTestGatewayPayment("user-1", "ord-test-gw", "CARD", "FAILED");
        assertFalse(failed.unlocked());
        assertEquals("FAILED", failed.status());
        verify(entitlementService, never()).grantForPaidOrder(any());

        var ok = sandboxSvc.completeTestGatewayPayment("user-1", "ord-test-gw", "UPI", "SUCCESS");
        assertTrue(ok.unlocked());
        assertEquals("PAID", ok.status());
        verify(entitlementService, times(1)).grantForPaidOrder(order);
    }

    @Test
    void verifiesWebsiteEmailCheckoutPaymentAndGrantsEntitlementForBuyerEmail() {
        UserDoc buyer = new UserDoc();
        buyer.setId("buyer-1");
        buyer.setEmail("reader@example.com");

        OrderDoc order = new OrderDoc();
        order.setId("ord-web-1");
        order.setOrderNumber("KQM-2026");
        order.setUserId("buyer-1");
        order.setItems(List.of(new OrderDoc.OrderLineItem("book-1", "Quantum Pathology", 74900, 0, 0, 74900)));

        PaymentDoc payment = new PaymentDoc();
        payment.setOrderId("ord-web-1");
        payment.setUserId("buyer-1");
        payment.setRazorpayOrderId("order_live_999");

        when(orderRepo.findById("ord-web-1")).thenReturn(Optional.of(order));
        when(userRepo.findById("buyer-1")).thenReturn(Optional.of(buyer));
        when(paymentRepo.findByRazorpayOrderId("order_live_999")).thenReturn(Optional.of(payment));

        String validSig = HmacUtil.hmacSha256Hex("order_live_999|pay_live_888", "rzp_test_secret");
        var res = service.verifyWebsiteRazorpayPayment(
            "Reader@Example.com", "ord-web-1", "order_live_999", "pay_live_888", validSig
        );
        assertTrue(res.confirmed());
        assertEquals("reader@example.com", res.customerEmail());
        assertEquals(List.of("Quantum Pathology"), res.unlockedBookTitles());
        verify(entitlementService, times(1)).grantForPaidOrder(order);
    }
}
