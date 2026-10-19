package com.project.order_and_delivery_management.user.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAvailabilitySessionResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAvailabilitySummaryResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperAvailabilityQueryService;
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
@RequestMapping("/shipper/availability-sessions")
@RequiredArgsConstructor
@Tag(
        name = "Shipper Availability",
        description = "API xem lịch sử sẵn sàng nhận đơn của Shipper"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperAvailabilityController {

    private final ShipperAvailabilityQueryService availabilityQueryService;

    @GetMapping
    @Operation(summary = "Xem lịch sử các phiên sẵn sàng nhận đơn")
    public ResponseEntity<ApiResponse<
            PagedData<ShipperAvailabilitySessionResponse>>> getHistory(
            @AuthenticationPrincipal JwtClaims principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                availabilityQueryService.getHistory(
                        principal.domain(),
                        principal.subjectId(),
                        page,
                        size
                )
        );
    }

    @GetMapping("/summary")
    @Operation(summary = "Xem tổng thời gian sẵn sàng nhận đơn đã lưu")
    public ResponseEntity<ApiResponse<
            ShipperAvailabilitySummaryResponse>> getSummary(
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                availabilityQueryService.getSummary(
                        principal.domain(),
                        principal.subjectId()
                )
        );
    }
}