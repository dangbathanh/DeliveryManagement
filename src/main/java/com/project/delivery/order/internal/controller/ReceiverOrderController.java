package com.project.delivery.order.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.order.api.dto.request.CancelOrderRequest;
import com.project.delivery.order.api.dto.response.OrderOutcomeVerificationResponse;
import com.project.delivery.order.api.dto.response.ReceiverOrderResponse;
import com.project.delivery.order.api.dto.response.ReceiverOrderSummaryResponse;
import com.project.delivery.order.api.service.ReceiverOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/receiver/orders")
@RequiredArgsConstructor
@Tag(
        name = "Receiver Order",
        description = "API tra cứu và hủy đơn dành cho Receiver có account"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class ReceiverOrderController {

    private final ReceiverOrderService receiverOrderService;

    @GetMapping
    @Operation(summary = "Receiver xem danh sách đơn gửi cho mình")
    public ResponseEntity<ApiResponse<
            PagedData<ReceiverOrderSummaryResponse>>> getOrders(
            @AuthenticationPrincipal AppPrincipal principal,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String orderCode,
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
                receiverOrderService.getOrders(
                        principal.subjectId(),
                        status,
                        orderCode,
                        createdFrom,
                        createdTo,
                        page,
                        size
                )
        );
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Receiver xem chi tiết đơn gửi cho mình")
    public ResponseEntity<ApiResponse<ReceiverOrderResponse>>
    getOrder(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                receiverOrderService.getOrder(
                        principal.subjectId(),
                        orderId
                )
        );
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Receiver hủy đơn trước khi lấy hàng")
    public ResponseEntity<ApiResponse<ReceiverOrderResponse>>
    cancelOrder(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long orderId,
            @Valid @RequestBody(required = false)
            CancelOrderRequest request
    ) {
        return ResponseUtils.success(
                receiverOrderService.cancelOrder(
                        principal.subjectId(),
                        orderId,
                        request == null ? null : request.reason()
                )
        );
    }

    @PostMapping("/{orderId}/delivery-verification")
    @Operation(summary = "Receiver xác nhận đã nhận hàng")
    public ResponseEntity<ApiResponse<OrderOutcomeVerificationResponse>>
    confirmDeliveryReceived(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                receiverOrderService.confirmDeliveryReceived(
                        principal.subjectId(),
                        orderId
                )
        );
    }

}
