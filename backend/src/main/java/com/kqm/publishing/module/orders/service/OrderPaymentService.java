package com.kqm.publishing.module.orders.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.HmacUtil;
import com.kqm.publishing.infrastructure.persistence.mongo.document.*;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.*;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.books.service.BookCatalogService;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import com.kqm.publishing.module.payments.service.GooglePlayVerifierService;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class OrderPaymentService {
    private final BookMongoRepository bookRepo;
    private final CouponMongoRepository couponRepo;
    private final OrderMongoRepository orderRepo;
    private final PaymentMongoRepository paymentRepo;
    private final PaymentWebhookEventMongoRepository webhookRepo;
    private final UserMongoRepository userRepo;
    private final EntitlementService entitlementService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final GooglePlayVerifierService googlePlayVerifier;

    public record QuoteSummary(
        long subtotalMinor,
        long discountTotalMinor,
        long taxTotalMinor,
        long grandTotalMinor,
        String currency,
        List<OrderDoc.OrderLineItem> items
    ) {}

    public record CreateOrderResult(
        String orderId,
        String orderNumber,
        String razorpayOrderId,
        long amountMinor,
        String currency,
        String razorpayKeyId
    ) {}

    public record GooglePlayPurchaseResult(
        String orderId,
        String orderNumber,
        String bookId,
        String productId,
        boolean unlocked,
        boolean pending,
        boolean acknowledged,
        String message
    ) {}

    public record WebsiteOrderResult(
        String orderId,
        String orderNumber,
        String razorpayOrderId,
        long amountMinor,
        String currency,
        String razorpayKeyId,
        String customerEmail,
        String bookTitlesSummary
    ) {}

    public record WebsitePaymentVerifyResult(
        boolean confirmed,
        String orderNumber,
        String customerEmail,
        List<String> unlockedBookTitles
    ) {}

    @Autowired
    public OrderPaymentService(
        BookMongoRepository bookRepo,
        CouponMongoRepository couponRepo,
        OrderMongoRepository orderRepo,
        PaymentMongoRepository paymentRepo,
        PaymentWebhookEventMongoRepository webhookRepo,
        UserMongoRepository userRepo,
        EntitlementService entitlementService,
        NotificationService notificationService,
        AuditService auditService,
        AppProperties properties,
        ObjectMapper objectMapper,
        GooglePlayVerifierService googlePlayVerifier
    ) {
        this.bookRepo = bookRepo;
        this.couponRepo = couponRepo;
        this.orderRepo = orderRepo;
        this.paymentRepo = paymentRepo;
        this.webhookRepo = webhookRepo;
        this.userRepo = userRepo;
        this.entitlementService = entitlementService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.googlePlayVerifier = googlePlayVerifier;
    }

    public OrderPaymentService(
        BookMongoRepository bookRepo,
        CouponMongoRepository couponRepo,
        OrderMongoRepository orderRepo,
        PaymentMongoRepository paymentRepo,
        PaymentWebhookEventMongoRepository webhookRepo,
        UserMongoRepository userRepo,
        EntitlementService entitlementService,
        NotificationService notificationService,
        AuditService auditService,
        AppProperties properties,
        ObjectMapper objectMapper
    ) {
        this(
            bookRepo, couponRepo, orderRepo, paymentRepo, webhookRepo, userRepo,
            entitlementService, notificationService, auditService, properties, objectMapper,
            new GooglePlayVerifierService(properties, objectMapper)
        );
    }

    public QuoteSummary calculateQuote(List<String> bookIds, String couponCode) {
        if (bookIds == null || bookIds.isEmpty()) {
            throw AppException.badRequest("EMPTY_CART", "At least one book must be selected.");
        }
        List<BookDoc> books = bookRepo.findAllById(bookIds);
        if (books.size() != bookIds.size()) {
            throw AppException.badRequest("INVALID_BOOK", "One or more selected books do not exist.");
        }
        for (BookDoc b : books) {
            if (!"PUBLISHED".equals(b.getStatus())) {
                throw AppException.badRequest("BOOK_UNAVAILABLE", "Book is not currently available for purchase: " + b.getTitle());
            }
        }

        long subtotal = 0;
        List<OrderDoc.OrderLineItem> lineItems = new ArrayList<>();
        for (BookDoc b : books) {
            long unitPrice = b.getDiscountPriceMinor() != null ? b.getDiscountPriceMinor() : b.getPriceMinor();
            subtotal += unitPrice;
            lineItems.add(new OrderDoc.OrderLineItem(b.getId(), b.getTitle(), unitPrice, 0, 0, unitPrice));
        }

        long discount = 0;
        if (couponCode != null && !couponCode.isBlank()) {
            CouponDoc coupon = couponRepo.findByCodeIgnoreCase(couponCode.trim())
                .orElseThrow(() -> AppException.badRequest("INVALID_COUPON", "Coupon code is invalid."));
            Instant now = Instant.now();
            if (!"ACTIVE".equals(coupon.getStatus())
                || (coupon.getValidFrom() != null && coupon.getValidFrom().isAfter(now))
                || (coupon.getValidUntil() != null && coupon.getValidUntil().isBefore(now))
                || (coupon.getUsageLimitTotal() != null && coupon.getUsedCount() >= coupon.getUsageLimitTotal())
                || (coupon.getMinOrderMinor() != null && subtotal < coupon.getMinOrderMinor())) {
                throw AppException.badRequest("COUPON_INELIGIBLE", "Coupon is expired or ineligible for this order.");
            }
            if ("PERCENTAGE".equals(coupon.getDiscountType())) {
                discount = (subtotal * coupon.getDiscountValue()) / 100;
            } else {
                discount = coupon.getDiscountValue();
            }
            if (coupon.getMaxDiscountMinor() != null) {
                discount = Math.min(discount, coupon.getMaxDiscountMinor());
            }
            discount = Math.min(discount, subtotal);
        }

        long grandTotal = Math.max(0, subtotal - discount);
        return new QuoteSummary(subtotal, discount, 0, grandTotal, "INR", lineItems);
    }

    public record TestGatewayOutcomeResult(
        String orderId,
        String orderNumber,
        String paymentId,
        String paymentMethod,
        String status,
        boolean unlocked,
        String message
    ) {}

    public TestGatewayOutcomeResult completeTestGatewayPayment(
        String userId,
        String orderId,
        String paymentMethod,
        String outcome
    ) {
        if (properties.razorpay().keySecret() != null && !properties.razorpay().keySecret().isBlank()) {
            throw AppException.forbidden("TEST_GATEWAY_DISABLED", "Test payment gateway is disabled when live Razorpay credentials are active.");
        }
        OrderDoc order = orderRepo.findById(orderId)
            .orElseThrow(() -> AppException.notFound("ORDER_NOT_FOUND", "Order not found."));
        if (!order.getUserId().equals(userId)) {
            throw AppException.forbidden("FORBIDDEN", "Order belongs to another account.");
        }
        PaymentDoc payment = paymentRepo.findByOrderId(orderId)
            .orElseThrow(() -> AppException.notFound("PAYMENT_NOT_FOUND", "Payment record not found."));

        String method = (paymentMethod == null || paymentMethod.isBlank()) ? "UPI" : paymentMethod.toUpperCase();
        String normalizedOutcome = outcome == null ? "FAILED" : outcome.trim().toUpperCase();
        String syntheticPayId = "pay_test_" + UUID.randomUUID().toString().substring(0, 10);

        payment.setGateway("TEST_GATEWAY_" + method);
        if ("SUCCESS".equals(normalizedOutcome)) {
            confirmPaymentAndGrantEntitlement(order, payment, syntheticPayId, true);
            return new TestGatewayOutcomeResult(
                order.getId(), order.getOrderNumber(), syntheticPayId, method,
                "PAID", true, "Payment captured (" + method + "). Book unlocked in your JSS library."
            );
        }

        if ("CANCELLED".equals(normalizedOutcome)) {
            payment.setRazorpayPaymentId(syntheticPayId);
            payment.setStatus("CANCELLED");
            payment.setFailureReason("Cancelled by user in test gateway");
            payment.setUpdatedAt(Instant.now());
            paymentRepo.save(payment);

            order.setStatus("CANCELLED");
            order.setUpdatedAt(Instant.now());
            orderRepo.save(order);
            auditService.record("USER", userId, "", "TEST_PAYMENT_CANCELLED", "ORDER", orderId, method);
            return new TestGatewayOutcomeResult(
                order.getId(), order.getOrderNumber(), syntheticPayId, method,
                "CANCELLED", false, "Payment cancelled. No entitlement granted."
            );
        }

        payment.setRazorpayPaymentId(syntheticPayId);
        payment.setStatus("FAILED");
        payment.setFailureReason("Simulated test gateway decline (" + method + ")");
        payment.setUpdatedAt(Instant.now());
        paymentRepo.save(payment);

        order.setStatus("FAILED");
        order.setUpdatedAt(Instant.now());
        orderRepo.save(order);
        auditService.record("USER", userId, "", "TEST_PAYMENT_FAILED", "ORDER", orderId, method);
        return new TestGatewayOutcomeResult(
            order.getId(), order.getOrderNumber(), syntheticPayId, method,
            "FAILED", false, "Test payment declined (" + method + "). Try another method or retry."
        );
    }

    public Map<String, Object> completeInAppTestPurchase(String userId, String bookId, String idempotencyKey) {
        if (properties.razorpay().keySecret() != null && !properties.razorpay().keySecret().isBlank()) {
            throw AppException.forbidden("TEST_PURCHASE_DISABLED", "Live Razorpay gateway is configured; use live billing.");
        }
        if (entitlementService.hasActiveEntitlement(userId, bookId)) {
            return Map.of("orderNumber", "ALREADY_OWNED", "bookId", bookId, "unlocked", true);
        }

        QuoteSummary quote = calculateQuote(List.of(bookId), null);
        OrderDoc order = new OrderDoc();
        order.setUserId(userId);
        order.setOrderNumber("KQM-APP-" + (System.currentTimeMillis() % 10_000_000));
        order.setItems(quote.items());
        order.setSubtotalMinor(quote.subtotalMinor());
        order.setDiscountTotalMinor(quote.discountTotalMinor());
        order.setTaxTotalMinor(quote.taxTotalMinor());
        order.setGrandTotalMinor(quote.grandTotalMinor());
        order.setCurrency(quote.currency());
        order.setBillingAddress(Map.of("channel", "JSS_MOBILE_DEMO"));
        order.setStatus("PAID");
        order.setInvoiceNumber("INV-" + order.getOrderNumber());
        orderRepo.save(order);

        PaymentDoc payment = new PaymentDoc();
        payment.setOrderId(order.getId());
        payment.setUserId(userId);
        payment.setGateway("JSS_IN_APP_TEST");
        payment.setRazorpayOrderId("demo_ord_" + order.getId().substring(0, 8));
        payment.setRazorpayPaymentId("demo_pay_" + UUID.randomUUID().toString().substring(0, 8));
        payment.setAmountMinor(order.getGrandTotalMinor());
        payment.setCurrency(order.getCurrency());
        payment.setRazorpaySignatureVerified(true);
        payment.setStatus("CAPTURED");
        payment.setIdempotencyKey(idempotencyKey);
        payment.setReconciledAt(Instant.now());
        paymentRepo.save(payment);

        entitlementService.grantForPaidOrder(order);
        auditService.record("USER", userId, "", "IN_APP_TEST_PURCHASE", "ORDER", order.getId(),
            "Unlocked book " + bookId + " via JSS test purchase");
        String unlockedTitle = quote.items().isEmpty() ? "Digital Edition" : quote.items().get(0).titleSnapshot();
        notificationService.recordInAppNotification(
            userId,
            "PURCHASE_CONFIRMED",
            "Book Unlocked: " + unlockedTitle,
            "Order " + order.getOrderNumber() + " completed. Open My Library to begin reading.",
            Map.of("actionRoute", "library", "orderNumber", order.getOrderNumber())
        );

        return Map.of("orderNumber", order.getOrderNumber(), "bookId", bookId, "unlocked", true);
    }

    public GooglePlayPurchaseResult verifyGooglePlayPurchase(
        String userId,
        String bookId,
        String productId,
        String purchaseToken,
        String playOrderId,
        String packageName
    ) {
        if (purchaseToken == null || purchaseToken.isBlank()) {
            throw AppException.badRequest("MISSING_PURCHASE_TOKEN", "Google Play purchase token is required.");
        }
        String normalizedToken = purchaseToken.trim();
        String tokenKey = "gplay:" + HmacUtil.sha256Hex(normalizedToken);

        var existingPaymentOpt = paymentRepo.findByIdempotencyKey(tokenKey);
        if (existingPaymentOpt.isPresent()) {
            PaymentDoc existing = existingPaymentOpt.get();
            if (!userId.equals(existing.getUserId())) {
                throw AppException.conflict(
                    "PURCHASE_TOKEN_IN_USE",
                    "This Google Play purchase is already associated with another JSS account."
                );
            }
            if ("CAPTURED".equals(existing.getStatus())) {
                OrderDoc existingOrder = orderRepo.findById(existing.getOrderId()).orElse(null);
                if (existingOrder != null) {
                    entitlementService.grantForPaidOrder(existingOrder, "GOOGLE_PLAY_BILLING");
                    return new GooglePlayPurchaseResult(
                        existingOrder.getId(), existingOrder.getOrderNumber(), bookId, productId,
                        true, false, true, "Book entitlement restored from your Google Play purchase."
                    );
                }
            }
        }

        BookDoc book = bookRepo.findById(bookId)
            .filter(b -> "PUBLISHED".equals(b.getStatus()))
            .orElseThrow(() -> AppException.notFound("BOOK_NOT_FOUND", "Published book not found."));

        String expectedSku = BookCatalogService.resolvePlayProductId(book);
        if (productId == null || !expectedSku.equalsIgnoreCase(productId.trim())) {
            throw AppException.badRequest(
                "PRODUCT_SKU_MISMATCH",
                "Google Play product ID does not match the selected edition."
            );
        }

        var verification = googlePlayVerifier.verifyAndAcknowledge(packageName, expectedSku, normalizedToken, playOrderId);
        if (verification.pending()) {
            return new GooglePlayPurchaseResult(
                null, null, bookId, expectedSku, false, true, false, verification.message()
            );
        }

        QuoteSummary quote = calculateQuote(List.of(bookId), null);
        OrderDoc order = new OrderDoc();
        order.setUserId(userId);
        order.setOrderNumber("KQM-GP-" + (System.currentTimeMillis() % 10_000_000));
        order.setItems(quote.items());
        order.setSubtotalMinor(quote.subtotalMinor());
        order.setDiscountTotalMinor(quote.discountTotalMinor());
        order.setTaxTotalMinor(quote.taxTotalMinor());
        order.setGrandTotalMinor(quote.grandTotalMinor());
        order.setCurrency(quote.currency());
        order.setBillingAddress(Map.of("channel", "GOOGLE_PLAY_BILLING", "productId", expectedSku));
        order.setStatus("PAID");
        order.setInvoiceNumber("INV-" + order.getOrderNumber());
        orderRepo.save(order);

        PaymentDoc payment = new PaymentDoc();
        payment.setOrderId(order.getId());
        payment.setUserId(userId);
        payment.setGateway("GOOGLE_PLAY");
        payment.setRazorpayOrderId(verification.orderId() != null && !verification.orderId().isBlank() ? verification.orderId() : "gp_" + order.getId());
        payment.setRazorpayPaymentId("gp_tok_" + HmacUtil.sha256Hex(normalizedToken).substring(0, 16));
        payment.setAmountMinor(order.getGrandTotalMinor());
        payment.setCurrency(order.getCurrency());
        payment.setRazorpaySignatureVerified(true);
        payment.setStatus("CAPTURED");
        payment.setIdempotencyKey(tokenKey);
        payment.setReconciledAt(Instant.now());
        paymentRepo.save(payment);

        entitlementService.grantForPaidOrder(order, "GOOGLE_PLAY_BILLING");
        auditService.record(
            "USER", userId, "", "GOOGLE_PLAY_PURCHASE_VERIFIED", "ORDER", order.getId(),
            "Unlocked " + book.getTitle() + " via Play SKU " + expectedSku
        );
        notificationService.recordInAppNotification(
            userId,
            "PURCHASE_CONFIRMED",
            "Book Unlocked: " + book.getTitle(),
            "Order " + order.getOrderNumber() + " via Google Play is confirmed. Start reading in My Library.",
            Map.of("actionRoute", "library", "orderNumber", order.getOrderNumber())
        );

        return new GooglePlayPurchaseResult(
            order.getId(), order.getOrderNumber(), bookId, expectedSku,
            true, false, verification.acknowledged(), verification.message()
        );
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(OrderPaymentService.class);

    public WebsiteOrderResult createWebsiteRazorpayOrder(
        String rawEmail,
        String fullName,
        String phone,
        List<String> bookIds,
        String couponCode,
        String idempotencyKey
    ) {
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase();
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw AppException.badRequest("INVALID_EMAIL", "Please enter a valid email address for book delivery.");
        }
        UserDoc buyer = userRepo.findByEmailIgnoreCase(email).orElseGet(() -> {
            UserDoc created = new UserDoc();
            created.setEmail(email);
            return userRepo.save(created);
        });
        if ("SUSPENDED".equals(buyer.getStatus()) || "DELETED".equals(buyer.getStatus())) {
            throw AppException.forbidden("ACCOUNT_SUSPENDED", "This email account is currently suspended.");
        }

        Map<String, String> billing = new HashMap<>();
        billing.put("channel", "WEBSITE_RAZORPAY");
        billing.put("email", email);
        if (fullName != null && !fullName.isBlank()) billing.put("fullName", fullName.trim());
        if (phone != null && !phone.isBlank()) billing.put("phone", phone.trim());

        String effectiveIdemKey = (idempotencyKey != null && !idempotencyKey.isBlank())
            ? idempotencyKey
            : "web-" + UUID.randomUUID();
        CreateOrderResult created = createOrderWithRazorpay(buyer.getId(), bookIds, couponCode, billing, effectiveIdemKey);
        OrderDoc order = orderRepo.findById(created.orderId()).orElse(null);
        String summary = (order != null && order.getItems() != null)
            ? order.getItems().stream().map(OrderDoc.OrderLineItem::titleSnapshot).reduce((a, b) -> a + ", " + b).orElse("Digital Editions")
            : "Knowledge of Quantum Medicine Editions";

        return new WebsiteOrderResult(
            created.orderId(),
            created.orderNumber(),
            created.razorpayOrderId(),
            created.amountMinor(),
            created.currency(),
            created.razorpayKeyId(),
            email,
            summary
        );
    }

    public WebsitePaymentVerifyResult verifyWebsiteRazorpayPayment(
        String rawEmail,
        String orderId,
        String razorpayOrderId,
        String razorpayPaymentId,
        String razorpaySignature
    ) {
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase();
        OrderDoc order = orderRepo.findById(orderId)
            .orElseThrow(() -> AppException.notFound("ORDER_NOT_FOUND", "Order not found."));
        UserDoc buyer = userRepo.findById(order.getUserId())
            .orElseThrow(() -> AppException.notFound("USER_NOT_FOUND", "Customer account not found."));
        if (!buyer.getEmail().equalsIgnoreCase(email)) {
            throw AppException.forbidden("EMAIL_MISMATCH", "Order email does not match verification email.");
        }

        boolean confirmed = verifyRazorpayPayment(
            buyer.getId(), orderId, razorpayOrderId, razorpayPaymentId, razorpaySignature
        );
        List<String> titles = order.getItems() != null
            ? order.getItems().stream().map(OrderDoc.OrderLineItem::titleSnapshot).toList()
            : List.of();
        return new WebsitePaymentVerifyResult(confirmed, order.getOrderNumber(), buyer.getEmail(), titles);
    }

    public CreateOrderResult createOrderWithRazorpay(
        String userId,
        List<String> bookIds,
        String couponCode,
        Map<String, String> billingAddress,
        String idempotencyKey
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw AppException.badRequest("MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required.");
        }

        var existingPayment = paymentRepo.findByIdempotencyKey(idempotencyKey);
        if (existingPayment.isPresent()) {
            PaymentDoc p = existingPayment.get();
            OrderDoc o = orderRepo.findById(p.getOrderId())
                .orElseThrow(() -> AppException.notFound("ORDER_NOT_FOUND", "Order missing."));
            return new CreateOrderResult(
                o.getId(), o.getOrderNumber(), p.getRazorpayOrderId(),
                p.getAmountMinor(), p.getCurrency(), properties.razorpay().keyId()
            );
        }

        QuoteSummary quote = calculateQuote(bookIds, couponCode);

        OrderDoc order = new OrderDoc();
        order.setUserId(userId);
        order.setOrderNumber("KQM-" + (System.currentTimeMillis() % 10_000_000));
        order.setItems(quote.items());
        order.setCouponCode(couponCode);
        order.setSubtotalMinor(quote.subtotalMinor());
        order.setDiscountTotalMinor(quote.discountTotalMinor());
        order.setTaxTotalMinor(quote.taxTotalMinor());
        order.setGrandTotalMinor(quote.grandTotalMinor());
        order.setCurrency(quote.currency());
        order.setBillingAddress(billingAddress == null ? Map.of() : billingAddress);
        order.setStatus("PAYMENT_PENDING");
        orderRepo.save(order);

        String razorpayOrderId = createRemoteRazorpayOrder(order);

        PaymentDoc payment = new PaymentDoc();
        payment.setOrderId(order.getId());
        payment.setUserId(userId);
        payment.setGateway("RAZORPAY");
        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setAmountMinor(order.getGrandTotalMinor());
        payment.setCurrency(order.getCurrency());
        payment.setStatus("INITIATED");
        payment.setIdempotencyKey(idempotencyKey);
        paymentRepo.save(payment);

        auditService.record("USER", userId, "", "ORDER_CREATED", "ORDER", order.getId(),
            "Created order " + order.getOrderNumber() + " total=" + order.getGrandTotalMinor());

        return new CreateOrderResult(
            order.getId(), order.getOrderNumber(), razorpayOrderId,
            order.getGrandTotalMinor(), order.getCurrency(), properties.razorpay().keyId()
        );
    }

    public boolean verifyRazorpayPayment(
        String userId,
        String orderId,
        String razorpayOrderId,
        String razorpayPaymentId,
        String razorpaySignature
    ) {
        OrderDoc order = orderRepo.findById(orderId)
            .orElseThrow(() -> AppException.notFound("ORDER_NOT_FOUND", "Order not found."));
        if (!order.getUserId().equals(userId)) {
            throw AppException.forbidden("FORBIDDEN", "Order belongs to another account.");
        }
        PaymentDoc payment = paymentRepo.findByRazorpayOrderId(razorpayOrderId)
            .orElseThrow(() -> AppException.notFound("PAYMENT_NOT_FOUND", "Payment record not found."));

        String secret = properties.razorpay().keySecret();
        if (secret == null || secret.isBlank()) {
            throw AppException.badRequest("RAZORPAY_NOT_CONFIGURED", "Razorpay secret credential is not configured on the server.");
        }
        String payload = razorpayOrderId + "|" + razorpayPaymentId;
        boolean valid = HmacUtil.verifyHmacSha256Hex(payload, secret, razorpaySignature);
        if (!valid) {
            payment.setStatus("FAILED");
            payment.setFailureReason("HMAC signature mismatch");
            payment.setUpdatedAt(Instant.now());
            paymentRepo.save(payment);

            order.setStatus("FAILED");
            order.setUpdatedAt(Instant.now());
            orderRepo.save(order);

            auditService.record("USER", userId, "", "PAYMENT_SIGNATURE_FAILED", "ORDER", orderId, "Invalid Razorpay signature");
            throw AppException.badRequest("INVALID_PAYMENT_SIGNATURE", "Payment signature verification failed.");
        }

        confirmPaymentAndGrantEntitlement(order, payment, razorpayPaymentId, true);
        return true;
    }

    public String handleRazorpayWebhook(String rawBody, String signatureHeader, String eventIdHeader) {
        boolean sigValid = HmacUtil.verifyHmacSha256Hex(rawBody, properties.razorpay().webhookSecret(), signatureHeader);
        if (!sigValid) {
            auditService.record("WEBHOOK", "razorpay", "", "WEBHOOK_INVALID_SIGNATURE", "WEBHOOK", eventIdHeader, "Rejected unsigned/invalid webhook");
            throw AppException.unauthorized("INVALID_WEBHOOK_SIGNATURE", "Webhook signature verification failed.");
        }

        String dedupEventId = (eventIdHeader != null && !eventIdHeader.isBlank())
            ? eventIdHeader
            : HmacUtil.sha256Hex(rawBody);

        if (webhookRepo.findByEventId(dedupEventId).isPresent()) {
            return "IGNORED_DUPLICATE";
        }

        PaymentWebhookEventDoc eventDoc = new PaymentWebhookEventDoc();
        eventDoc.setEventId(dedupEventId);
        eventDoc.setSignatureValid(true);
        eventDoc.setPayloadJson(rawBody);
        webhookRepo.save(eventDoc);

        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String eventType = root.path("event").asText("");
            eventDoc.setEventType(eventType);

            JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
            String rzpOrderId = paymentEntity.path("order_id").asText("");
            String rzpPaymentId = paymentEntity.path("id").asText("");

            if (!rzpOrderId.isBlank()) {
                paymentRepo.findByRazorpayOrderId(rzpOrderId).ifPresent(payment -> {
                    OrderDoc order = orderRepo.findById(payment.getOrderId()).orElse(null);
                    if (order == null) return;

                    if ("payment.captured".equals(eventType) || "order.paid".equals(eventType)) {
                        confirmPaymentAndGrantEntitlement(order, payment, rzpPaymentId, true);
                    } else if ("payment.failed".equals(eventType)) {
                        if (!"PAID".equals(order.getStatus())) {
                            payment.setStatus("FAILED");
                            payment.setFailureReason(paymentEntity.path("error_description").asText("Payment failed"));
                            paymentRepo.save(payment);
                            order.setStatus("FAILED");
                            orderRepo.save(order);
                        }
                    } else if ("refund.processed".equals(eventType)) {
                        processRefundEffects(order, payment, "Razorpay webhook refund.processed");
                    }
                });
            }

            eventDoc.setProcessingStatus("PROCESSED");
            eventDoc.setProcessedAt(Instant.now());
            webhookRepo.save(eventDoc);
            return "PROCESSED";
        } catch (Exception ex) {
            eventDoc.setProcessingStatus("FAILED");
            eventDoc.setErrorMessage(ex.getMessage());
            webhookRepo.save(eventDoc);
            throw AppException.badRequest("WEBHOOK_PROCESSING_ERROR", "Unable to parse webhook payload.");
        }
    }

    public void issueAdminRefund(String orderId, String adminId, String reason) {
        OrderDoc order = orderRepo.findById(orderId)
            .orElseThrow(() -> AppException.notFound("ORDER_NOT_FOUND", "Order not found."));
        PaymentDoc payment = paymentRepo.findByOrderId(orderId)
            .orElseThrow(() -> AppException.notFound("PAYMENT_NOT_FOUND", "Payment not found."));
        processRefundEffects(order, payment, reason);
        auditService.record("ADMIN", adminId, "", "ORDER_REFUNDED", "ORDER", orderId, reason);
    }

    private void confirmPaymentAndGrantEntitlement(OrderDoc order, PaymentDoc payment, String rzpPaymentId, boolean sigVerified) {
        if ("CAPTURED".equals(payment.getStatus()) && "PAID".equals(order.getStatus())) {
            entitlementService.grantForPaidOrder(order);
            return;
        }
        payment.setRazorpayPaymentId(rzpPaymentId);
        payment.setRazorpaySignatureVerified(sigVerified);
        payment.setStatus("CAPTURED");
        payment.setReconciledAt(Instant.now());
        payment.setUpdatedAt(Instant.now());
        paymentRepo.save(payment);

        order.setStatus("PAID");
        order.setInvoiceNumber("INV-" + order.getOrderNumber());
        order.setUpdatedAt(Instant.now());
        orderRepo.save(order);

        entitlementService.grantForPaidOrder(order);
        auditService.record("SYSTEM", order.getUserId(), "", "PAYMENT_CONFIRMED", "ORDER", order.getId(),
            "Granted entitlements for " + order.getOrderNumber());

        userRepo.findById(order.getUserId()).ifPresent(u -> notificationService.sendEmail(
            u.getId(), u.getEmail(), "PURCHASE_CONFIRMATION",
            "Order Confirmed: " + order.getOrderNumber(),
            "Thank you for purchasing from Knowledge of Quantum Medicine. Your digital editions are now unlocked in the JSS mobile app."
        ));
        String firstTitle = (order.getItems() != null && !order.getItems().isEmpty())
            ? order.getItems().get(0).titleSnapshot()
            : "Digital Editions";
        notificationService.recordInAppNotification(
            order.getUserId(),
            "PURCHASE_CONFIRMED",
            "Order Confirmed: " + firstTitle,
            "Order " + order.getOrderNumber() + " is confirmed and unlocked in My Library.",
            Map.of("actionRoute", "library", "orderNumber", order.getOrderNumber())
        );
    }

    private void processRefundEffects(OrderDoc order, PaymentDoc payment, String reason) {
        payment.setStatus("REFUNDED");
        payment.setRefundedAmountMinor(payment.getAmountMinor());
        payment.setUpdatedAt(Instant.now());
        paymentRepo.save(payment);

        order.setStatus("REFUNDED");
        order.setUpdatedAt(Instant.now());
        orderRepo.save(order);

        entitlementService.revokeForOrder(order.getId(), reason);
    }

    private String createRemoteRazorpayOrder(OrderDoc order) {
        String keyId = properties.razorpay().keyId();
        String keySecret = properties.razorpay().keySecret();
        if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank()) {
            // Safe placeholder id when Razorpay sandbox keys are not yet injected in local dev
            return "order_dev_" + order.getId().substring(0, 12);
        }
        try {
            if (order.getGrandTotalMinor() < 100) {
                throw AppException.badRequest("AMOUNT_TOO_LOW", "Order total must be at least ₹1.00 for Razorpay checkout.");
            }
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            JSONObject options = new JSONObject();
            options.put("amount", order.getGrandTotalMinor());
            options.put("currency", order.getCurrency());
            options.put("receipt", order.getOrderNumber());
            Order rzpOrder = client.orders.create(options);
            return rzpOrder.get("id");
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Razorpay order initialization failed for order {}: {}", order.getOrderNumber(), ex.getMessage());
            throw AppException.badRequest("RAZORPAY_ORDER_FAILED", "Failed to initialize Razorpay order: " + ex.getMessage());
        }
    }
}
