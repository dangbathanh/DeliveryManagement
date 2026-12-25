package com.project.delivery.assignment.internal.controller;

import com.project.delivery.assignment.api.dto.response.ShipperAssignmentResponse;
import com.project.delivery.assignment.api.dto.response.ShipperOfferResponse;
import com.project.delivery.assignment.api.service.ShipperOfferService;
import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
    public ResponseEntity<ApiResponse<List<ShipperOfferResponse>>> getOffers(
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                offerService.getOffers(principal.subjectId())
        );
    }

    @PostMapping("/{offerId}/accept")
    @Operation(summary = "Shipper chấp nhận Offer")
    public ResponseEntity<ApiResponse<ShipperAssignmentResponse>>
    acceptOffer(
            @AuthenticationPrincipal AppPrincipal principal,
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
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long offerId
    ) {
        offerService.rejectOffer(
                principal.subjectId(),
                offerId
        );

        return ResponseUtils.success(null);
    }


}
