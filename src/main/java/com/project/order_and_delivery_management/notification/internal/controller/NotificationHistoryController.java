package com.project.order_and_delivery_management.notification.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.constant.NotificationCategory;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.notification.api.dto.response.NotificationHistoryResponse;
import com.project.order_and_delivery_management.notification.api.service.NotificationHistoryService;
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

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@Tag(
        name = "Notification History",
        description = "API xem các thông báo gần đây"
)
@SecurityRequirement(
        name = OpenAPIConfig.SECURITY_SCHEME_NAME
)
@PreAuthorize(
        "hasAnyAuthority('ACCOUNT_CUSTOMER', 'ACCOUNT_SHIPPER')"
)
public class NotificationHistoryController {

    private final NotificationHistoryService
            notificationHistoryService;

    @GetMapping
    @Operation(summary = "Xem các thông báo gần nhất")
    public ResponseEntity<ApiResponse<
            List<NotificationHistoryResponse>>>
    getRecentNotifications(
            @AuthenticationPrincipal JwtClaims principal,
            @RequestParam(required = false)
            NotificationCategory category
    ) {
        return ResponseUtils.success(
                notificationHistoryService
                        .getRecentNotifications(
                                principal.domain(),
                                principal.subjectId(),
                                category
                        )
        );
    }
}