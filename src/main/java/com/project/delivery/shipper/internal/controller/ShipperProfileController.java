package com.project.delivery.shipper.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.shipper.api.dto.response.ShipperProfileResponse;
import com.project.delivery.shipper.api.service.ShipperProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/shipper/profile")
@RequiredArgsConstructor
@Tag(name = "Shipper Profile", description = "API hồ sơ cá nhân của Shipper")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperProfileController {

    private final ShipperProfileService profileService;

    @GetMapping
    @Operation(summary = "Shipper xem hồ sơ của mình")
    public ResponseEntity<ApiResponse<ShipperProfileResponse>> getProfile(
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                profileService.getProfile(principal.subjectId())
        );
    }
}
