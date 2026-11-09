package com.project.delivery.notification.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.constant.NotificationCategory;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.notification.api.dto.response.NotificationHistoryResponse;
import com.project.delivery.notification.api.service.NotificationHistoryService;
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
            @AuthenticationPrincipal AppPrincipal principal,
            @RequestParam(required = false)
            NotificationCategory category
    ) {
        return ResponseUtils.success(
                notificationHistoryService
                        .getRecentNotifications(
                                principal.accountType(),
                                principal.subjectId(),
                                category
                        )
        );
    }
}
