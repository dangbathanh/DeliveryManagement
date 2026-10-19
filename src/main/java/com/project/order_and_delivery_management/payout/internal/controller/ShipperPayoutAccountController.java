package com.project.order_and_delivery_management.payout.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.payout.api.dto.request.UpdatePayoutAccountRequest;
import com.project.order_and_delivery_management.payout.api.dto.response.PayoutAccountResponse;
import com.project.order_and_delivery_management.payout.api.service.ShipperPayoutAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/shipper/payout-account")
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
@Tag(
        name = "Shipper Payout Account",
        description = "Shipper quản lý tài khoản nhận tiền"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperPayoutAccountController {

    private final ShipperPayoutAccountService
            payoutAccountService;

    @GetMapping
    @Operation(summary = "Xem tài khoản nhận tiền hiện hành")
    public ResponseEntity<ApiResponse<
            PayoutAccountResponse>> getAccount(
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                payoutAccountService.getAccount(
                        principal.subjectId()
                )
        );
    }

    @PutMapping
    @Operation(summary = "Tạo hoặc thay thế tài khoản nhận tiền")
    public ResponseEntity<ApiResponse<
            PayoutAccountResponse>> replaceAccount(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody
            UpdatePayoutAccountRequest request
    ) {
        return ResponseUtils.success(
                payoutAccountService.replaceAccount(
                        principal.subjectId(),
                        request
                )
        );
    }

    @DeleteMapping
    @Operation(summary = "Vô hiệu hóa tài khoản nhận tiền")
    public ResponseEntity<ApiResponse<Void>> deactivateAccount(
            @AuthenticationPrincipal JwtClaims principal
    ) {
        payoutAccountService.deactivateAccount(
                principal.subjectId()
        );

        return ResponseUtils.success(null);
    }
}