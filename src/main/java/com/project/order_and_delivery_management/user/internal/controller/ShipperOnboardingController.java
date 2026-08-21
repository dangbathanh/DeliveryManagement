package com.project.order_and_delivery_management.user.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.user.api.dto.request.SubmitShipperRegistrationFiles;
import com.project.order_and_delivery_management.user.api.dto.request.SubmitShipperRegistrationRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOnboardingStatusResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperOnboardingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/shipper/onboarding")
@RequiredArgsConstructor
@Tag(name = "Shipper Onboarding", description = "API hồ sơ đăng ký Shipper")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperOnboardingController {

    private final ShipperOnboardingService onboardingService;

    @PostMapping(
            value = "/registrations",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @Operation(summary = "Nộp hồ sơ đăng ký Shipper")
    public ResponseEntity<ApiResponse<ShipperOnboardingStatusResponse>> submit(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestPart("data") SubmitShipperRegistrationRequest request,
            @RequestPart(value = "identityImageFront", required = false)
            MultipartFile identityImageFront,
            @RequestPart(value = "identityImageBack", required = false)
            MultipartFile identityImageBack,
            @RequestPart(value = "driverLicenseFront", required = false)
            MultipartFile driverLicenseFront,
            @RequestPart(value = "vehicleRegistration", required = false)
            MultipartFile vehicleRegistration
    ) {
        SubmitShipperRegistrationFiles files =
                new SubmitShipperRegistrationFiles(
                        identityImageFront,
                        identityImageBack,
                        driverLicenseFront,
                        vehicleRegistration
                );

        return ResponseUtils.success(
                onboardingService.submit(
                        principal.domain(),
                        principal.subjectId(),
                        request,
                        files
                )
        );
    }

    @GetMapping("/status")
    @Operation(summary = "Xem trạng thái onboarding hiện tại")
    public ResponseEntity<ApiResponse<ShipperOnboardingStatusResponse>> getStatus(
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                onboardingService.getStatus(
                        principal.domain(),
                        principal.subjectId()
                )
        );
    }
}