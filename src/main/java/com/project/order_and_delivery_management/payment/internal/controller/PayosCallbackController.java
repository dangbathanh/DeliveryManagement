package com.project.order_and_delivery_management.payment.internal.controller;

import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.payment.api.dto.response.PayosRedirectResponse;
import com.project.order_and_delivery_management.payment.internal.service.PayosWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.project.order_and_delivery_management.payment.internal.dto.request.PayosWebhookRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/payments/payos")
@Tag(
        name = "payOS Callback",
        description = "Browser redirect callback của payOS"
)
public class PayosCallbackController {

    private final PayosWebhookService webhookService;

    @GetMapping("/return")
    @Operation(summary = "Nhận browser return từ payOS")
    public ResponseEntity<ApiResponse<PayosRedirectResponse>>
    handleReturn(
            @RequestParam(required = false)
            String code,
            @RequestParam(name = "id", required = false)
            String paymentLinkId,
            @RequestParam(required = false)
            Boolean cancel,
            @RequestParam(required = false)
            String status,
            @RequestParam(required = false)
            Long orderCode
    ) {
        return createResponse(
                "RETURN",
                code,
                paymentLinkId,
                cancel,
                status,
                orderCode
        );
    }

    @GetMapping("/cancel")
    @Operation(summary = "Nhận browser cancel từ payOS")
    public ResponseEntity<ApiResponse<PayosRedirectResponse>>
    handleCancel(
            @RequestParam(required = false)
            String code,
            @RequestParam(name = "id", required = false)
            String paymentLinkId,
            @RequestParam(required = false)
            Boolean cancel,
            @RequestParam(required = false)
            String status,
            @RequestParam(required = false)
            Long orderCode
    ) {
        return createResponse(
                "CANCEL",
                code,
                paymentLinkId,
                cancel,
                status,
                orderCode
        );
    }

    @PostMapping("/webhook")
    @Operation(summary = "Nhận webhook thanh toán từ payOS")
    public ResponseEntity<ApiResponse<Void>> handleWebhook(
            @RequestBody PayosWebhookRequest request
    ) {
        webhookService.process(request);
        return ResponseUtils.success(null);
    }


    private ResponseEntity<ApiResponse<PayosRedirectResponse>>
    createResponse(
            String callbackType,
            String code,
            String paymentLinkId,
            Boolean cancel,
            String status,
            Long orderCode
    ) {
        return ResponseUtils.success(
                new PayosRedirectResponse(
                        callbackType,
                        code,
                        paymentLinkId,
                        cancel,
                        status,
                        orderCode
                )
        );
    }
}