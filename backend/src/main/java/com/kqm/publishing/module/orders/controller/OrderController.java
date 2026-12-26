package com.kqm.publishing.module.orders.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.common.security.RateLimitService;
import com.kqm.publishing.infrastructure.persistence.mongo.document.OrderDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.OrderMongoRepository;
import com.kqm.publishing.module.orders.service.OrderPaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderPaymentService orderPaymentService;
    private final OrderMongoRepository orderRepo;
    private final RateLimitService rateLimitService;

    public OrderController(
        OrderPaymentService orderPaymentService,
        OrderMongoRepository orderRepo,
        RateLimitService rateLimitService
    ) {
        this.orderPaymentService = orderPaymentService;
        this.orderRepo = orderRepo;
        this.rateLimitService = rateLimitService;
    }

    public record QuoteRequest(@NotEmpty List<String> bookIds, String couponCode) {}
    public record MobilePurchaseRequest(@NotEmpty String bookId) {}
    public record CreateOrderRequest(
        @NotEmpty List<String> bookIds,
        String couponCode,
        Map<String, String> billingAddress
    ) {}

    public record WebsiteCheckoutRequest(
        @NotBlank @Email String email,
        String fullName,
        String phone,
        @NotEmpty List<String> bookIds,
        String couponCode
    ) {}

    @PostMapping("/website-checkout")
    public ApiResponse<OrderPaymentService.WebsiteOrderResult> websiteCheckout(
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
        @Valid @RequestBody WebsiteCheckoutRequest req,
        HttpServletRequest http
    ) {
        String forwarded = http.getHeader("X-Forwarded-For");
        String ip = (forwarded != null && !forwarded.isBlank()) ? forwarded.split(",")[0].trim() : http.getRemoteAddr();
        rateLimitService.checkLimit("web-checkout:" + ip, 30, Duration.ofMinutes(10));
        return ApiResponse.ok(orderPaymentService.createWebsiteRazorpayOrder(
            req.email(), req.fullName(), req.phone(), req.bookIds(), req.couponCode(), idempotencyKey
        ));
    }

    @PostMapping("/quote")
    public ApiResponse<OrderPaymentService.QuoteSummary> quote(@Valid @RequestBody QuoteRequest req) {
        return ApiResponse.ok(orderPaymentService.calculateQuote(req.bookIds(), req.couponCode()));
    }

    @PostMapping("/mobile-demo-purchase")
    public ApiResponse<Map<String, Object>> mobileDemoPurchase(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
        @Valid @RequestBody Map<String, String> req
    ) {
        String bookId = req.get("bookId");
        if (bookId == null || bookId.isBlank()) {
            throw AppException.badRequest("INVALID_BOOK", "bookId is required.");
        }
        return ApiResponse.ok(orderPaymentService.completeInAppTestPurchase(principal.userId(), bookId, idempotencyKey));
    }

    @PostMapping
    public ApiResponse<OrderPaymentService.CreateOrderResult> create(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
        @Valid @RequestBody CreateOrderRequest req
    ) {
        return ApiResponse.ok(orderPaymentService.createOrderWithRazorpay(
            principal.userId(), req.bookIds(), req.couponCode(), req.billingAddress(), idempotencyKey
        ));
    }

    @GetMapping
    public ApiResponse<List<OrderDoc>> listMyOrders(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return ApiResponse.ok(orderRepo.findByUserIdOrderByCreatedAtDesc(principal.userId()));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderDoc> getOrder(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String orderId
    ) {
        OrderDoc order = orderRepo.findById(orderId)
            .orElseThrow(() -> AppException.notFound("ORDER_NOT_FOUND", "Order not found."));
        if (!order.getUserId().equals(principal.userId()) && !principal.isAdmin()) {
            throw AppException.forbidden("FORBIDDEN", "Access denied.");
        }
        return ApiResponse.ok(order);
    }
}
