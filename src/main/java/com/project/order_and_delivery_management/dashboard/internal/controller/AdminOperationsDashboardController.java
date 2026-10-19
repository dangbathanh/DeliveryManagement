package com.project.order_and_delivery_management.dashboard.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.dashboard.api.dto.response.AdminDetailedStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.AdminOperationsDashboardResponse;
import com.project.order_and_delivery_management.dashboard.api.service.AdminOperationsDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/admin/dashboard")
@RequiredArgsConstructor
@Tag(
        name = "Admin Operations Dashboard",
        description = "API tổng hợp trạng thái vận hành hiện tại"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize(
        "hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')"
)
public class AdminOperationsDashboardController {

    private final AdminOperationsDashboardService dashboardService;

    @GetMapping("/operations")
    @Operation(summary = "Admin xem dashboard vận hành")
    public ResponseEntity<ApiResponse<AdminOperationsDashboardResponse>> getDashboard() {
        return ResponseUtils.success(dashboardService.getDashboard());
    }

    @GetMapping("/statistics")
    @Operation(summary = "Admin xem thống kê vận hành theo khoảng thời gian")
    public ResponseEntity<ApiResponse<AdminDetailedStatisticsResponse>>
    getDetailedStatistics(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant from,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant to
    ) {
        return ResponseUtils.success(
                dashboardService.getDetailedStatistics(from, to)
        );
    }
}
