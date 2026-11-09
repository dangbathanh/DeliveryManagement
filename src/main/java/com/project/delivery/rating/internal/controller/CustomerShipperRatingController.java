package com.project.delivery.rating.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.rating.api.dto.request.CreateShipperRatingRequest;
import com.project.delivery.rating.api.dto.response.ShipperRatingResponse;
import com.project.delivery.rating.api.service.ShipperRatingService;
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
@RequestMapping("/customer/orders")
@RequiredArgsConstructor
@Tag(
        name = "Customer Shipper Rating",
        description = "Customer đánh giá Shipper đã hoàn thành Order"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class CustomerShipperRatingController {

    private final ShipperRatingService shipperRatingService;

    @PostMapping("/{orderId}/shipper-rating")
    @Operation(
            summary = "Owner đánh giá Shipper hoàn thành đơn"
    )
    public ResponseEntity<ApiResponse<ShipperRatingResponse>>
    rateShipper(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long orderId,
            @Valid @RequestBody CreateShipperRatingRequest request
    ) {
        return ResponseUtils.success(
                shipperRatingService.rateShipper(
                        principal.subjectId(),
                        orderId,
                        request
                )
        );
    }

    @GetMapping("/{orderId}/shipper-rating")
    @Operation(
            summary = "Owner xem đánh giá Shipper của đơn"
    )
    public ResponseEntity<ApiResponse<ShipperRatingResponse>>
    getOrderRating(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                shipperRatingService.getOrderRating(
                        principal.subjectId(),
                        orderId
                )
        );
    }

}
