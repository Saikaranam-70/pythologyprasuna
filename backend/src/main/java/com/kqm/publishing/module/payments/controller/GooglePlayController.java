package com.kqm.publishing.module.payments.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.module.orders.service.OrderPaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments/google-play")
public class GooglePlayController {
    private final OrderPaymentService orderPaymentService;

    public GooglePlayController(OrderPaymentService orderPaymentService) {
        this.orderPaymentService = orderPaymentService;
    }

    public record VerifyGooglePlayRequest(
        @NotBlank String bookId,
        @NotBlank String productId,
        @NotBlank String purchaseToken,
        String playOrderId,
        String packageName
    ) {}

    @PostMapping("/verify")
    public ApiResponse<OrderPaymentService.GooglePlayPurchaseResult> verify(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @Valid @RequestBody VerifyGooglePlayRequest req
    ) {
        return ApiResponse.ok(orderPaymentService.verifyGooglePlayPurchase(
            principal.userId(),
            req.bookId(),
            req.productId(),
            req.purchaseToken(),
            req.playOrderId(),
            req.packageName()
        ));
    }
}
