package com.project.delivery.shipper.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.shipper.api.dto.request.RejectShipperRegistrationRequest;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationDetailResponse;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationReviewResponse;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationSummaryResponse;
import com.project.delivery.shipper.api.service.ShipperRegistrationReviewService;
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
            @AuthenticationPrincipal AppPrincipal principal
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
            @AuthenticationPrincipal AppPrincipal principal,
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
