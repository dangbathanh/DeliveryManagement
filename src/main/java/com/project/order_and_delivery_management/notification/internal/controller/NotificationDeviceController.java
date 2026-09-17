package com.project.order_and_delivery_management.notification.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.notification.api.dto.request.RegisterNotificationDeviceRequest;
import com.project.order_and_delivery_management.notification.api.dto.response.NotificationDeviceResponse;
import com.project.order_and_delivery_management.notification.api.service.NotificationDeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notifications/devices")
@RequiredArgsConstructor
@Tag(
        name = "Notification Device",
        description = "API quản lý thiết bị nhận push notification"
)
@SecurityRequirement(
        name = OpenAPIConfig.SECURITY_SCHEME_NAME
)
@PreAuthorize(
        "hasAnyAuthority('ACCOUNT_CUSTOMER', 'ACCOUNT_SHIPPER')"
)
public class NotificationDeviceController {

    private final NotificationDeviceService deviceService;

    @PostMapping
    @Operation(summary = "Đăng ký thiết bị nhận push notification")
    public ResponseEntity<ApiResponse<NotificationDeviceResponse>>
    register(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody
            RegisterNotificationDeviceRequest request
    ) {
        return ResponseUtils.success(
                deviceService.register(
                        principal.domain(),
                        principal.subjectId(),
                        request
                )
        );
    }

    @DeleteMapping("/{deviceId}")
    @Operation(summary = "Ngừng nhận push trên thiết bị")
    public ResponseEntity<ApiResponse<Void>> deactivate(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long deviceId
    ) {
        deviceService.deactivate(
                principal.domain(),
                principal.subjectId(),
                deviceId
        );

        return ResponseUtils.success(null);
    }
}