package com.project.delivery.tracking.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.tracking.api.dto.request.UpdateDeliveryTrackingLocationRequest;
import com.project.delivery.tracking.api.dto.response.DeliveryTrackingUpdateResponse;
import com.project.delivery.tracking.api.service.DeliveryTrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/shipper/assignments")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
public class ShipperDeliveryTrackingController {

    private final DeliveryTrackingService trackingService;

    @PutMapping("/{assignmentId}/tracking-location")
    @Operation(summary = "Shipper cập nhật vị trí của Assignment hiện tại")
    public ResponseEntity<ApiResponse<DeliveryTrackingUpdateResponse>> update(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId,
            @Valid @RequestBody UpdateDeliveryTrackingLocationRequest request
    ) {
        return ResponseUtils.success(
                trackingService.update(
                        principal.subjectId(),
                        assignmentId,
                        request
                )
        );
    }
}
