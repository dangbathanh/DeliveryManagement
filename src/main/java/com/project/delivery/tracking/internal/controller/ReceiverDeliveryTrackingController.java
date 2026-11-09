package com.project.delivery.tracking.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.tracking.api.dto.response.DeliveryTrackingLocationResponse;
import com.project.delivery.tracking.api.service.DeliveryTrackingService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/receiver/orders")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
public class ReceiverDeliveryTrackingController {

    private final DeliveryTrackingService trackingService;

    @GetMapping("/{orderId}/tracking-location")
    public ResponseEntity<ApiResponse<DeliveryTrackingLocationResponse>> get(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                trackingService.getForReceiver(
                        principal.subjectId(),
                        orderId
                )
        );
    }
}
