package com.project.delivery.voucher.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.constant.VoucherStatus;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.voucher.api.dto.request.CreateVoucherRequest;
import com.project.delivery.voucher.api.dto.request.UpdateVoucherRequest;
import com.project.delivery.voucher.api.dto.response.VoucherResponse;
import com.project.delivery.voucher.api.dto.response.VoucherSummaryResponse;
import com.project.delivery.voucher.api.service.AdminVoucherService;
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
    public ResponseEntity<ApiResponse<PagedData<VoucherSummaryResponse>>>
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
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody
            CreateVoucherRequest request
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
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody
            UpdateVoucherRequest request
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
            @AuthenticationPrincipal AppPrincipal principal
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
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                adminVoucherService.disableVoucher(
                        voucherId,
                        principal.subjectId()
                )
        );
    }
}
