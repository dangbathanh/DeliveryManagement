package com.project.order_and_delivery_management.payment.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.payment.api.dto.response.PaymentAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.ReceiverPaymentResponse;
import com.project.order_and_delivery_management.payment.api.service.ReceiverPaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/receiver/orders")
@RequiredArgsConstructor
@Tag(
        name = "Receiver Payment",
        description = "API thanh toán online dành cho Receiver có account"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class ReceiverPaymentController {

    private final ReceiverPaymentService receiverPaymentService;

    @PostMapping("/{orderId}/payment-attempts")
    @Operation(summary = "Receiver tạo phiên thanh toán payOS")
    public ResponseEntity<ApiResponse<PaymentAttemptResponse>>
    createPaymentAttempt(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId,
            @RequestHeader("Idempotency-Key")
            String idempotencyKey
    ) {
        return ResponseUtils.success(
                receiverPaymentService.createPaymentAttempt(
                        principal.subjectId(),
                        orderId,
                        idempotencyKey
                )
        );
    }

    @GetMapping("/{orderId}/payment")
    @Operation(summary = "Receiver xem trạng thái thanh toán Order")
    public ResponseEntity<ApiResponse<ReceiverPaymentResponse>>
    getPayment(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                receiverPaymentService.getPayment(
                        principal.subjectId(),
                        orderId
                )
        );
    }


}