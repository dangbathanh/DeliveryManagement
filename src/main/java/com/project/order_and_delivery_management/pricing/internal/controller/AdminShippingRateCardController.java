package com.project.order_and_delivery_management.pricing.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.constant.ShippingRateCardStatus;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.pricing.api.dto.request.SaveShippingRateCardRequest;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingRateCardDetailResponse;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingRateCardSummaryResponse;
import com.project.order_and_delivery_management.pricing.api.service.AdminShippingRateCardService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/pricing/rate-cards")
@RequiredArgsConstructor
@Tag(
        name = "Admin Shipping Rate Card",
        description = "API quản lý bảng giá vận chuyển"
)
@SecurityRequirement(
        name = OpenAPIConfig.SECURITY_SCHEME_NAME
)
@PreAuthorize(
        "hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')"
)
public class AdminShippingRateCardController {

    private final AdminShippingRateCardService service;

    @GetMapping
    public ResponseEntity<ApiResponse<
                    PagedData<ShippingRateCardSummaryResponse>>> getRateCards(
            @RequestParam(required = false)
            ShippingRateCardStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                service.getRateCards(status, page, size)
        );
    }

    @GetMapping("/{rateCardId}")
    public ResponseEntity<ApiResponse<
            ShippingRateCardDetailResponse>> getRateCard(
            @PathVariable Long rateCardId
    ) {
        return ResponseUtils.success(
                service.getRateCard(rateCardId)
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<
            ShippingRateCardDetailResponse>> createRateCard(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody
            SaveShippingRateCardRequest request
    ) {
        return ResponseUtils.success(
                service.createRateCard(
                        principal.subjectId(),
                        request
                ),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{rateCardId}")
    public ResponseEntity<ApiResponse<
            ShippingRateCardDetailResponse>> updateRateCard(
            @PathVariable Long rateCardId,
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody
            SaveShippingRateCardRequest request
    ) {
        return ResponseUtils.success(
                service.updateRateCard(
                        rateCardId,
                        principal.subjectId(),
                        request
                )
        );
    }

    @PostMapping("/{rateCardId}/activate")
    public ResponseEntity<ApiResponse<
            ShippingRateCardDetailResponse>> activateRateCard(
            @PathVariable Long rateCardId,
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                service.activateRateCard(
                        rateCardId,
                        principal.subjectId()
                )
        );
    }
}