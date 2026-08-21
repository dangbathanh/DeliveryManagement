package com.project.order_and_delivery_management.user.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.user.api.dto.request.UpdateShipperOnlineStatusRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOnlineStatusResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperOnlineStatusService;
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
@RequestMapping("/shipper/online-status")
@RequiredArgsConstructor
@Tag(name = "Shipper Online Status", description = "API bật/tắt nhận đơn của Shipper")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperOnlineStatusController {

    private final ShipperOnlineStatusService onlineStatusService;

    @GetMapping
    @Operation(summary = "Xem trạng thái nhận đơn hiện tại")
    public ResponseEntity<ApiResponse<ShipperOnlineStatusResponse>> getOnlineStatus(
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                onlineStatusService.getOnlineStatus(
                        principal.domain(),
                        principal.subjectId()
                )
        );
    }

    @PutMapping
    @Operation(summary = "Bật hoặc tắt nhận đơn")
    public ResponseEntity<ApiResponse<ShipperOnlineStatusResponse>> updateOnlineStatus(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody UpdateShipperOnlineStatusRequest request
    ) {
        return ResponseUtils.success(
                onlineStatusService.updateOnlineStatus(
                        principal.domain(),
                        principal.subjectId(),
                        request
                )
        );
    }
}