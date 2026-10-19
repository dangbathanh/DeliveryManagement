package com.project.order_and_delivery_management.tracking.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.tracking.api.dto.response.DeliveryTrackingLocationResponse;
import com.project.order_and_delivery_management.tracking.api.service.DeliveryTrackingService;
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
            @AuthenticationPrincipal JwtClaims principal,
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
