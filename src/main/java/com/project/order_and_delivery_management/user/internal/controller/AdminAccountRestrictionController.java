package com.project.order_and_delivery_management.user.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.user.api.dto.request.BanAccountRequest;
import com.project.order_and_delivery_management.user.api.dto.request.SuspendAccountRequest;
import com.project.order_and_delivery_management.user.api.dto.response.AccountRestrictionResponse;
import com.project.order_and_delivery_management.user.api.service.AccountRestrictionService;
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
@RequestMapping("/admin/accounts")
@RequiredArgsConstructor
@Tag(name = "Admin Account Restriction", description = "API đình chỉ và cấm tài khoản Customer/Shipper")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')")
public class AdminAccountRestrictionController {

    private final AccountRestrictionService accountRestrictionService;

    @PostMapping("/customers/{customerId}/suspend")
    @Operation(summary = "Đình chỉ có thời hạn tài khoản Customer")
    public ResponseEntity<ApiResponse<AccountRestrictionResponse>> suspendCustomer(
            @PathVariable Long customerId,
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody SuspendAccountRequest request
    ) {
        return ResponseUtils.success(accountRestrictionService.suspend(
                AuthDomain.CUSTOMER, customerId, principal.subjectId(), request));
    }

    @PostMapping("/customers/{customerId}/ban")
    @Operation(summary = "Cấm không thời hạn tài khoản Customer")
    public ResponseEntity<ApiResponse<AccountRestrictionResponse>> banCustomer(
            @PathVariable Long customerId,
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody BanAccountRequest request
    ) {
        return ResponseUtils.success(accountRestrictionService.ban(
                AuthDomain.CUSTOMER, customerId, principal.subjectId(), request));
    }

    @PostMapping("/customers/{customerId}/restore")
    @Operation(summary = "Khôi phục tài khoản Customer")
    public ResponseEntity<ApiResponse<AccountRestrictionResponse>> restoreCustomer(
            @PathVariable Long customerId,
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(accountRestrictionService.restore(
                AuthDomain.CUSTOMER, customerId, principal.subjectId()));
    }

    @PostMapping("/shippers/{shipperId}/suspend")
    @Operation(summary = "Đình chỉ có thời hạn tài khoản Shipper")
    public ResponseEntity<ApiResponse<AccountRestrictionResponse>> suspendShipper(
            @PathVariable Long shipperId,
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody SuspendAccountRequest request
    ) {
        return ResponseUtils.success(accountRestrictionService.suspend(
                AuthDomain.SHIPPER, shipperId, principal.subjectId(), request));
    }

    @PostMapping("/shippers/{shipperId}/ban")
    @Operation(summary = "Cấm không thời hạn tài khoản Shipper")
    public ResponseEntity<ApiResponse<AccountRestrictionResponse>> banShipper(
            @PathVariable Long shipperId,
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody BanAccountRequest request
    ) {
        return ResponseUtils.success(accountRestrictionService.ban(
                AuthDomain.SHIPPER, shipperId, principal.subjectId(), request));
    }

    @PostMapping("/shippers/{shipperId}/restore")
    @Operation(summary = "Khôi phục tài khoản Shipper")
    public ResponseEntity<ApiResponse<AccountRestrictionResponse>> restoreShipper(
            @PathVariable Long shipperId,
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(accountRestrictionService.restore(
                AuthDomain.SHIPPER, shipperId, principal.subjectId()));
    }
}