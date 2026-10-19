package com.project.order_and_delivery_management.payment.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.payment.api.dto.response.PaymentAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.ShippingFeePaymentResponse;
import com.project.order_and_delivery_management.payment.api.service.CustomerShippingFeePaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/customer/orders")
@RequiredArgsConstructor
@Tag(
        name = "Customer Shipping Fee Payment",
        description = "Customer thanh toán phí giao hàng online"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class CustomerShippingFeePaymentController {

    private final CustomerShippingFeePaymentService paymentService;

    @PostMapping("/{orderId}/shipping-fee/payment-attempts")
    @Operation(summary = "Tạo checkout thanh toán phí giao hàng")
    public ResponseEntity<ApiResponse<PaymentAttemptResponse>>
    createPaymentAttempt(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId,
            @RequestHeader("Idempotency-Key")
            String idempotencyKey
    ) {
        return ResponseUtils.success(
                paymentService.createPaymentAttempt(
                        principal.subjectId(),
                        orderId,
                        idempotencyKey
                )
        );
    }

    @GetMapping("/{orderId}/shipping-fee/payment")
    @Operation(
            summary = "Xem trạng thái thanh toán và hoàn phí giao"
    )
    public ResponseEntity<ApiResponse<ShippingFeePaymentResponse>>
    getPayment(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                paymentService.getPayment(
                        principal.subjectId(),
                        orderId
                )
        );
    }
}