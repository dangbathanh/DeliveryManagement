package com.project.delivery.voucher.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.voucher.api.dto.response.AvailableVoucherResponse;
import com.project.delivery.voucher.api.service.CustomerVoucherService;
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

@RestController
@RequestMapping("/customer/vouchers")
@RequiredArgsConstructor
@Tag(
        name = "Customer Voucher",
        description = "API tra cứu Voucher khả dụng"
)
@SecurityRequirement(
        name = OpenAPIConfig.SECURITY_SCHEME_NAME
)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class CustomerVoucherController {

    private final CustomerVoucherService customerVoucherService;

    @GetMapping
    @Operation(
            summary = "Customer xem Voucher khả dụng theo phí vận chuyển"
    )
    public ResponseEntity<ApiResponse<
            PagedData<AvailableVoucherResponse>>>
    getAvailableVouchers(
            @AuthenticationPrincipal AppPrincipal principal,
            @RequestParam long grossShippingFee,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                customerVoucherService.getAvailableVouchers(
                        principal.subjectId(),
                        grossShippingFee,
                        page,
                        size
                )
        );
    }
}
