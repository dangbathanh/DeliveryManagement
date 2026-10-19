package com.project.order_and_delivery_management.payment.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.payment.api.dto.request.CreateWalletTopUpRequest;
import com.project.order_and_delivery_management.payment.api.dto.response.WalletTopUpAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.WalletTopUpResponse;
import com.project.order_and_delivery_management.payment.api.service.ShipperWalletTopUpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/shipper/wallet/top-ups")
@RequiredArgsConstructor
@Tag(
        name = "Shipper Wallet Top-up",
        description = "Shipper nạp tiền trực tuyến vào ví"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperWalletTopUpController {

    private final ShipperWalletTopUpService topUpService;

    @PostMapping
    @Operation(summary = "Tạo checkout nạp tiền vào ví")
    public ResponseEntity<ApiResponse<
            WalletTopUpAttemptResponse>> createTopUp(
            @AuthenticationPrincipal JwtClaims principal,
            @RequestHeader("Idempotency-Key")
            String idempotencyKey,
            @Valid @RequestBody
            CreateWalletTopUpRequest request
    ) {
        return ResponseUtils.success(
                topUpService.createTopUp(
                        principal.subjectId(),
                        request.amount(),
                        idempotencyKey
                )
        );
    }

    @GetMapping("/{topUpId}")
    @Operation(summary = "Xem trạng thái nạp tiền vào ví")
    public ResponseEntity<ApiResponse<
            WalletTopUpResponse>> getTopUp(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long topUpId
    ) {
        return ResponseUtils.success(
                topUpService.getTopUp(
                        principal.subjectId(),
                        topUpId
                )
        );
    }

}