package com.project.delivery.shipper.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.shipper.api.dto.request.UpdateCodAdvanceLimitRequest;
import com.project.delivery.shipper.api.dto.response.CodAdvanceLimitResponse;
import com.project.delivery.shipper.api.service.ShipperCodAdvanceLimitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/shipper/cod-advance-limit")
@RequiredArgsConstructor
@Tag(name = "Shipper COD Advance Limit", description = "API hạn mức ứng COD của Shipper")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperCodAdvanceLimitController {

    private final ShipperCodAdvanceLimitService codAdvanceLimitService;

    @GetMapping
    @Operation(summary = "Shipper xem hạn mức ứng COD của mình")
    public ResponseEntity<ApiResponse<CodAdvanceLimitResponse>> getLimit(
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                codAdvanceLimitService.getLimit(principal.subjectId())
        );
    }

    @PutMapping
    @Operation(summary = "Shipper đặt số tiền COD tối đa có thể ứng cho một đơn")
    public ResponseEntity<ApiResponse<CodAdvanceLimitResponse>> updateLimit(
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody UpdateCodAdvanceLimitRequest request
    ) {
        return ResponseUtils.success(
                codAdvanceLimitService.updateLimit(principal.subjectId(), request)
        );
    }
}
