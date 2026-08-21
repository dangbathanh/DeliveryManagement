package com.project.order_and_delivery_management.voucher.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.constant.VoucherStatus;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.voucher.api.dto.request.UpsertVoucherRequest;
import com.project.order_and_delivery_management.voucher.api.dto.response.VoucherResponse;
import com.project.order_and_delivery_management.voucher.api.service.AdminVoucherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/vouchers")
@RequiredArgsConstructor
@Tag(
        name = "Admin Voucher",
        description = "API quản lý Voucher của nền tảng"
)
@SecurityRequirement(
        name = OpenAPIConfig.SECURITY_SCHEME_NAME
)
@PreAuthorize(
        "hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')"
)
public class AdminVoucherController {

    private final AdminVoucherService adminVoucherService;

    @GetMapping
    @Operation(summary = "Admin xem danh sách Voucher")
    public ResponseEntity<ApiResponse<PagedData<VoucherResponse>>>
    getVouchers(
            @RequestParam(required = false)
            VoucherStatus status,
            @RequestParam(defaultValue = "0")
            int page,
            @RequestParam(defaultValue = "20")
            int size
    ) {
        return ResponseUtils.success(
                adminVoucherService.getVouchers(
                        status,
                        page,
                        size
                )
        );
    }

    @GetMapping("/{voucherId}")
    @Operation(summary = "Admin xem chi tiết Voucher")
    public ResponseEntity<ApiResponse<VoucherResponse>>
    getVoucher(
            @PathVariable Long voucherId
    ) {
        return ResponseUtils.success(
                adminVoucherService.getVoucher(voucherId)
        );
    }

    @PostMapping
    @Operation(summary = "Admin tạo Voucher DRAFT")
    public ResponseEntity<ApiResponse<VoucherResponse>>
    createVoucher(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody
            UpsertVoucherRequest request
    ) {
        return ResponseUtils.success(
                adminVoucherService.createVoucher(
                        principal.subjectId(),
                        request
                ),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{voucherId}")
    @Operation(summary = "Admin sửa Voucher DRAFT")
    public ResponseEntity<ApiResponse<VoucherResponse>>
    updateVoucher(
            @PathVariable Long voucherId,
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody
            UpsertVoucherRequest request
    ) {
        return ResponseUtils.success(
                adminVoucherService.updateVoucher(
                        voucherId,
                        principal.subjectId(),
                        request
                )
        );
    }

    @PostMapping("/{voucherId}/activate")
    @Operation(summary = "Admin kích hoạt Voucher DRAFT")
    public ResponseEntity<ApiResponse<VoucherResponse>>
    activateVoucher(
            @PathVariable Long voucherId,
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                adminVoucherService.activateVoucher(
                        voucherId,
                        principal.subjectId()
                )
        );
    }

    @PostMapping("/{voucherId}/disable")
    @Operation(summary = "Admin vô hiệu hóa Voucher ACTIVE")
    public ResponseEntity<ApiResponse<VoucherResponse>>
    disableVoucher(
            @PathVariable Long voucherId,
            @AuthenticationPrincipal JwtClaims principal
    ) {
        return ResponseUtils.success(
                adminVoucherService.disableVoucher(
                        voucherId,
                        principal.subjectId()
                )
        );
    }
}