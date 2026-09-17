package com.project.order_and_delivery_management.assignment.internal.controller;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperAssignmentResponse;
import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperOfferResponse;
import com.project.order_and_delivery_management.assignment.api.service.ShipperOfferService;
import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/shipper/offers")
@RequiredArgsConstructor
@Tag(
        name = "Shipper Offer",
        description = "API xem đề xuất giao hàng dành cho Shipper"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperOfferController {

    private final ShipperOfferService offerService;

    @GetMapping
    @Operation(summary = "Shipper xem các Offer đang chờ phản hồi")
    public ResponseEntity<ApiResponse<
            PagedData<ShipperOfferResponse>>> getOffers(
            @AuthenticationPrincipal JwtClaims principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                offerService.getOffers(
                        principal.subjectId(),
                        page,
                        size
                )
        );
    }

    @GetMapping("/{offerId}")
    @Operation(summary = "Shipper xem chi tiết một Offer")
    public ResponseEntity<ApiResponse<ShipperOfferResponse>>
    getOffer(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long offerId
    ) {
        return ResponseUtils.success(
                offerService.getOffer(
                        principal.subjectId(),
                        offerId
                )
        );
    }

    @PostMapping("/{offerId}/accept")
    @Operation(summary = "Shipper chấp nhận Offer")
    public ResponseEntity<ApiResponse<ShipperAssignmentResponse>>
    acceptOffer(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long offerId
    ) {
        return ResponseUtils.success(
                offerService.acceptOffer(
                        principal.subjectId(),
                        offerId
                )
        );
    }

    @PostMapping("/{offerId}/reject")
    @Operation(summary = "Shipper từ chối Offer")
    public ResponseEntity<ApiResponse<Void>> rejectOffer(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long offerId
    ) {
        offerService.rejectOffer(
                principal.subjectId(),
                offerId
        );

        return ResponseUtils.success(null);
    }


}