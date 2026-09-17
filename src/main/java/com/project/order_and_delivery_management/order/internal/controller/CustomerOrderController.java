package com.project.order_and_delivery_management.order.internal.controller;

import com.project.order_and_delivery_management.assignment.api.service.CustomerMatchingService;
import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.order.api.dto.request.CancelOrderRequest;
import com.project.order_and_delivery_management.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.order_and_delivery_management.order.api.dto.response.CustomerOrderSummaryResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderOutcomeVerificationResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderResponse;
import com.project.order_and_delivery_management.order.api.service.CustomerOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import com.project.order_and_delivery_management.order.api.dto.request.PreviewCustomerOrderPricingRequest;
import com.project.order_and_delivery_management.order.api.dto.response.CustomerOrderPricingPreviewResponse;

@RestController
@RequestMapping("/customer/orders")
@RequiredArgsConstructor
@Tag(
        name = "Customer Order",
        description = "API tạo và tra cứu đơn giao hàng của Customer"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class CustomerOrderController {

    private final CustomerOrderService customerOrderService;
    private final CustomerMatchingService customerMatchingService;

    @PostMapping("/pricing-preview")
    @Operation(summary = "Customer xem trước phí giao và phí hoàn nếu giao thất bại")
    public ResponseEntity<ApiResponse<CustomerOrderPricingPreviewResponse>> previewOrder(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody PreviewCustomerOrderPricingRequest request
    ) {
        return ResponseUtils.success(
                customerOrderService.previewOrder(
                        principal.subjectId(),
                        request
                )
        );
    }

    @GetMapping
    @Operation(summary = "Customer xem danh sách đơn đã tạo")
    public ResponseEntity<ApiResponse<
            PagedData<CustomerOrderSummaryResponse>>> getOrders(
            @AuthenticationPrincipal JwtClaims principal,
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
                customerOrderService.getOrders(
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
    @Operation(summary = "Customer xem chi tiết đơn đã tạo")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                customerOrderService.getOrder(
                        principal.subjectId(),
                        orderId
                )
        );
    }

    @PostMapping
    @Operation(summary = "Customer tạo đơn giao hàng")
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody CreateCustomerOrderRequest request
    ) {
        OrderResponse response = customerOrderService.createOrder(
                principal.subjectId(),
                request
        );

        return ResponseUtils.success(response, HttpStatus.CREATED);
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Customer hủy đơn trước khi lấy hàng")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId,
            @Valid @RequestBody(required = false)
            CancelOrderRequest request
    ) {
        return ResponseUtils.success(
                customerOrderService.cancelOrder(
                        principal.subjectId(),
                        orderId,
                        request == null ? null : request.reason()
                )
        );
    }

    @PostMapping("/{orderId}/matching/retry")
    @Operation(summary = "Customer yêu cầu tìm Shipper lại")
    public ResponseEntity<ApiResponse<Void>> retryMatching(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId
    ) {
        customerMatchingService.retry(
                orderId,
                principal.subjectId()
        );

        return ResponseUtils.success(null);
    }

    @PostMapping("/{orderId}/delivery-verification")
    @Operation(
            summary = "Sender xác nhận giao hàng khi Receiver không có account"
    )
    public ResponseEntity<ApiResponse<OrderOutcomeVerificationResponse>>
    confirmDeliveryReceived(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                customerOrderService.confirmDeliveryReceived(
                        principal.subjectId(),
                        orderId
                )
        );
    }

    @PostMapping("/{orderId}/return-verification")
    @Operation(summary = "Sender xác nhận đã nhận lại hàng hoàn")
    public ResponseEntity<ApiResponse<OrderOutcomeVerificationResponse>>
    confirmReturnReceived(
            @AuthenticationPrincipal JwtClaims principal,
            @PathVariable Long orderId
    ) {
        return ResponseUtils.success(
                customerOrderService.confirmReturnReceived(
                        principal.subjectId(),
                        orderId
                )
        );
    }

}
