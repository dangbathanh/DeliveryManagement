package com.project.delivery.shipper.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.shipper.api.dto.response.ShipperAvailabilitySessionResponse;
import com.project.delivery.shipper.api.dto.response.ShipperAvailabilitySummaryResponse;
import com.project.delivery.shipper.api.service.ShipperAvailabilityQueryService;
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
            @AuthenticationPrincipal AppPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                availabilityQueryService.getHistory(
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
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                availabilityQueryService.getSummary(
                        principal.subjectId()
                )
        );
    }
}
