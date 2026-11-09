package com.project.delivery.shipper.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.shipper.api.dto.request.UpdateShipperOnlineStatusRequest;
import com.project.delivery.shipper.api.dto.response.ShipperOnlineStatusResponse;
import com.project.delivery.shipper.api.service.ShipperOnlineStatusService;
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
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                onlineStatusService.getOnlineStatus(
                        principal.subjectId()
                )
        );
    }

    @PutMapping
    @Operation(summary = "Bật hoặc tắt nhận đơn")
    public ResponseEntity<ApiResponse<ShipperOnlineStatusResponse>> updateOnlineStatus(
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody UpdateShipperOnlineStatusRequest request
    ) {
        return ResponseUtils.success(
                onlineStatusService.updateOnlineStatus(
                        principal.subjectId(),
                        request
                )
        );
    }
}
