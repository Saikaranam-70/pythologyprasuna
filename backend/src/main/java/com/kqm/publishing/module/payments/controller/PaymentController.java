package com.kqm.publishing.module.payments.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.module.orders.service.OrderPaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments/razorpay")
public class PaymentController {
    private final OrderPaymentService orderPaymentService;

    public PaymentController(OrderPaymentService orderPaymentService) {
        this.orderPaymentService = orderPaymentService;
    }

    public record VerifyPaymentRequest(
        @NotBlank String orderId,
        @NotBlank String razorpay_order_id,
        @NotBlank String razorpay_payment_id,
        @NotBlank String razorpay_signature
    ) {}

    public record VerifyWebsitePaymentRequest(
        @NotBlank @Email String email,
        @NotBlank String orderId,
        @NotBlank String razorpay_order_id,
        @NotBlank String razorpay_payment_id,
        @NotBlank String razorpay_signature
    ) {}

    @PostMapping("/verify-website")
    public ApiResponse<OrderPaymentService.WebsitePaymentVerifyResult> verifyWebsite(
        @Valid @RequestBody VerifyWebsitePaymentRequest req
    ) {
        return ApiResponse.ok(orderPaymentService.verifyWebsiteRazorpayPayment(
            req.email(),
            req.orderId(),
            req.razorpay_order_id(),
            req.razorpay_payment_id(),
            req.razorpay_signature()
        ));
    }

    @PostMapping("/verify")
    public ApiResponse<Map<String, Boolean>> verify(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @Valid @RequestBody VerifyPaymentRequest req
    ) {
        boolean confirmed = orderPaymentService.verifyRazorpayPayment(
            principal.userId(),
            req.orderId(),
            req.razorpay_order_id(),
            req.razorpay_payment_id(),
            req.razorpay_signature()
        );
        return ApiResponse.ok(Map.of("confirmed", confirmed));
    }

    @PostMapping("/webhook")
    public ApiResponse<Map<String, String>> webhook(
        @RequestBody String rawBody,
        @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
        @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId
    ) {
        String status = orderPaymentService.handleRazorpayWebhook(rawBody, signature, eventId);
        return ApiResponse.ok(Map.of("status", status));
    }
}
