package com.project.delivery.admin.internal.controller;

import com.project.delivery.admin.api.dto.request.AdminBanAccountRequest;
import com.project.delivery.admin.api.dto.request.AdminSuspendAccountRequest;
import com.project.delivery.admin.api.dto.response.AdminAccountRestrictionResponse;
import com.project.delivery.admin.api.service.AdminAccountRestrictionService;
import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/accounts")
@RequiredArgsConstructor
@Tag(name = "Admin Account Restriction", description = "API đình chỉ và cấm tài khoản Customer/Shipper")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')")
public class AdminAccountRestrictionController {

    private final AdminAccountRestrictionService adminAccountRestrictionService;

    @PostMapping("/customers/{customerId}/suspend")
    @Operation(summary = "Đình chỉ có thời hạn tài khoản Customer")
    public ResponseEntity<ApiResponse<AdminAccountRestrictionResponse>> suspendCustomer(
            @PathVariable Long customerId,
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody AdminSuspendAccountRequest request
    ) {
        return ResponseUtils.success(adminAccountRestrictionService.suspendCustomer(
                customerId,
                principal.subjectId(),
                request
        ));
    }

    @PostMapping("/customers/{customerId}/ban")
    @Operation(summary = "Cấm không thời hạn tài khoản Customer")
    public ResponseEntity<ApiResponse<AdminAccountRestrictionResponse>> banCustomer(
            @PathVariable Long customerId,
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody AdminBanAccountRequest request
    ) {
        return ResponseUtils.success(adminAccountRestrictionService.banCustomer(
                customerId,
                principal.subjectId(),
                request
        ));
    }

    @PostMapping("/customers/{customerId}/restore")
    @Operation(summary = "Khôi phục tài khoản Customer")
    public ResponseEntity<ApiResponse<AdminAccountRestrictionResponse>> restoreCustomer(
            @PathVariable Long customerId,
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(adminAccountRestrictionService.restoreCustomer(
                customerId,
                principal.subjectId()
        ));
    }

    @PostMapping("/shippers/{shipperId}/suspend")
    @Operation(summary = "Đình chỉ có thời hạn tài khoản Shipper")
    public ResponseEntity<ApiResponse<AdminAccountRestrictionResponse>> suspendShipper(
            @PathVariable Long shipperId,
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody AdminSuspendAccountRequest request
    ) {
        return ResponseUtils.success(adminAccountRestrictionService.suspendShipper(
                shipperId,
                principal.subjectId(),
                request
        ));
    }

    @PostMapping("/shippers/{shipperId}/ban")
    @Operation(summary = "Cấm không thời hạn tài khoản Shipper")
    public ResponseEntity<ApiResponse<AdminAccountRestrictionResponse>> banShipper(
            @PathVariable Long shipperId,
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody AdminBanAccountRequest request
    ) {
        return ResponseUtils.success(adminAccountRestrictionService.banShipper(
                shipperId,
                principal.subjectId(),
                request
        ));
    }

    @PostMapping("/shippers/{shipperId}/restore")
    @Operation(summary = "Khôi phục tài khoản Shipper")
    public ResponseEntity<ApiResponse<AdminAccountRestrictionResponse>> restoreShipper(
            @PathVariable Long shipperId,
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(adminAccountRestrictionService.restoreShipper(
                shipperId,
                principal.subjectId()
        ));
    }
}
