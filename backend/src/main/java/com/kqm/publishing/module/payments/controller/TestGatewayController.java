package com.kqm.publishing.module.payments.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.module.orders.service.OrderPaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments/test-gateway")
public class TestGatewayController {
    private final OrderPaymentService orderPaymentService;

    public TestGatewayController(OrderPaymentService orderPaymentService) {
        this.orderPaymentService = orderPaymentService;
    }

    public record CompleteTestPaymentRequest(
        @NotBlank String orderId,
        String paymentMethod,
        @NotBlank String outcome
    ) {}

    @PostMapping("/complete")
    public ApiResponse<OrderPaymentService.TestGatewayOutcomeResult> complete(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @Valid @RequestBody CompleteTestPaymentRequest req
    ) {
        return ApiResponse.ok(orderPaymentService.completeTestGatewayPayment(
            principal.userId(), req.orderId(), req.paymentMethod(), req.outcome()
        ));
    }
}
