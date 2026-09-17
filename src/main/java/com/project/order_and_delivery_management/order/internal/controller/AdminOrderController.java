package com.project.order_and_delivery_management.order.internal.controller;

import com.project.order_and_delivery_management.assignment.api.dto.response.AdminOrderAssignmentResponse;
import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.order.api.dto.response.AdminOrderDetailResponse;
import com.project.order_and_delivery_management.order.api.dto.response.AdminOrderSummaryResponse;
import com.project.order_and_delivery_management.order.api.service.AdminOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/admin/orders")
@RequiredArgsConstructor
@Tag(
        name = "Admin Order",
        description = "API tra cứu và giám sát đơn hàng"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize(
        "hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')"
)
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    @GetMapping
    @Operation(summary = "Admin xem danh sách đơn hàng")
    public ResponseEntity<ApiResponse<
            PagedData<AdminOrderSummaryResponse>>> getOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String orderCode,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long receiverCustomerId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant createdFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant createdTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                adminOrderService.getOrders(
                        status,
                        orderCode,
                        customerId,
                        receiverCustomerId,
                        createdFrom,
                        createdTo,
                        page,
                        size
                )
        );
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Admin xem chi tiết đơn hàng")
    public ResponseEntity<ApiResponse<
            AdminOrderDetailResponse>> getOrder(
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                adminOrderService.getOrder(orderId)
        );
    }

    @GetMapping("/{orderId}/assignments")
    @Operation(summary = "Admin xem chuỗi Assignment của đơn hàng")
    public ResponseEntity<ApiResponse<
            PagedData<AdminOrderAssignmentResponse>>> getAssignments(
            @PathVariable Long orderId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                adminOrderService.getAssignments(
                        orderId,
                        page,
                        size
                )
        );
    }

}