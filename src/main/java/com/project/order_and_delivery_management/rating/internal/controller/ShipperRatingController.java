package com.project.order_and_delivery_management.rating.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.rating.api.dto.response.ShipperReceivedRatingResponse;
import com.project.order_and_delivery_management.rating.api.service.ShipperRatingQueryService;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRatingStats;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/shipper/ratings")
@RequiredArgsConstructor
@Tag(
        name = "Shipper Rating",
        description = "API xem điểm và đánh giá của Shipper"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperRatingController {

    private final ShipperRatingQueryService shipperRatingQueryService;

    @GetMapping("/stats")
    @Operation(summary = "Shipper xem thống kê đánh giá của bản thân")
    public ResponseEntity<ApiResponse<ShipperRatingStats>>
    getStats(
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                shipperRatingQueryService.getStats(
                        principal.subjectId()
                )
        );
    }

    @GetMapping
    @Operation(summary = "Shipper xem các đánh giá đã nhận")
    public ResponseEntity<ApiResponse<
            PagedData<ShipperReceivedRatingResponse>>> getRatings(
            @AuthenticationPrincipal JwtClaims principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                shipperRatingQueryService.getRatings(
                        principal.subjectId(),
                        page,
                        size
                )
        );
    }
}