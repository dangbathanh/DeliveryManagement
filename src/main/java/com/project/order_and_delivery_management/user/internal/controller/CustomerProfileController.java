package com.project.order_and_delivery_management.user.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.user.api.dto.request.UpdateCustomerProfileRequest;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerProfileResponse;
import com.project.order_and_delivery_management.user.api.service.CustomerProfileService;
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
@RequestMapping("/customer/profile")
@RequiredArgsConstructor
@Tag(name = "Customer Profile", description = "API hồ sơ cá nhân Customer")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class CustomerProfileController {

    private final CustomerProfileService customerProfileService;

    @GetMapping
    @Operation(summary = "Xem hồ sơ Customer hiện tại")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> getProfile(
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(customerProfileService.getProfile(principal.subjectId()));
    }

    @PutMapping
    @Operation(summary = "Cập nhật hồ sơ Customer hiện tại")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> updateProfile(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody UpdateCustomerProfileRequest request
    ) {
        return ResponseUtils.success(customerProfileService.updateProfile(principal.subjectId(), request));
    }
}