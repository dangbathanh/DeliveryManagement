package com.project.order_and_delivery_management.user.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.constant.ShipperRegistrationStatus;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.user.api.dto.request.RejectShipperRegistrationRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationDetailResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationReviewResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationSummaryResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperRegistrationReviewService;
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
@RequestMapping("/admin/shipper-registrations")
@RequiredArgsConstructor
@Tag(
        name = "Admin Shipper Registration",
        description = "API xét duyệt hồ sơ đăng ký Shipper"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')")
public class AdminShipperRegistrationController {

    private final ShipperRegistrationReviewService registrationReviewService;

    @GetMapping
    @Operation(summary = "Lấy danh sách hồ sơ đăng ký Shipper")
    public ResponseEntity<ApiResponse<
            PagedData<ShipperRegistrationSummaryResponse>>> getRegistrations(
            @RequestParam(defaultValue = "PENDING")
            ShipperRegistrationStatus status,
            @RequestParam(defaultValue = "0")
            int page,
            @RequestParam(defaultValue = "20")
            int size
    ) {
        return ResponseUtils.success(
                registrationReviewService.getRegistrations(
                        status,
                        page,
                        size
                )
        );
    }

    @GetMapping("/{registrationId}")
    @Operation(summary = "Lấy chi tiết hồ sơ đăng ký Shipper")
    public ResponseEntity<ApiResponse<ShipperRegistrationDetailResponse>>
    getRegistrationDetail(
            @PathVariable Long registrationId
    ) {
        return ResponseUtils.success(
                registrationReviewService.getRegistrationDetail(
                        registrationId
                )
        );
    }
    @PostMapping("/{registrationId}/approve")
    @Operation(summary = "Duyệt hồ sơ đăng ký Shipper")
    public ResponseEntity<ApiResponse<ShipperRegistrationReviewResponse>>
    approve(
            @PathVariable Long registrationId,
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                registrationReviewService.approve(
                        registrationId,
                        principal.subjectId()
                )
        );
    }
    @PostMapping("/{registrationId}/reject")
    @Operation(summary = "Từ chối hồ sơ đăng ký Shipper")
    public ResponseEntity<ApiResponse<ShipperRegistrationReviewResponse>>
    reject(
            @PathVariable Long registrationId,
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody RejectShipperRegistrationRequest request
    ) {
        return ResponseUtils.success(
                registrationReviewService.reject(
                        registrationId,
                        principal.subjectId(),
                        request
                )
        );
    }

}