package com.project.delivery.payout.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.payout.api.dto.request.CreateWithdrawalRequest;
import com.project.delivery.payout.api.dto.response.WithdrawalResponse;
import com.project.delivery.payout.api.service.ShipperWithdrawalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/shipper/withdrawals")
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
@Tag(
        name = "Shipper Withdrawal",
        description = "Shipper rút tiền từ tài khoản thu nhập"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperWithdrawalController {

    private final ShipperWithdrawalService withdrawalService;

    @PostMapping
    @Operation(summary = "Tạo yêu cầu rút tiền")
    public ResponseEntity<ApiResponse<
            WithdrawalResponse>> createWithdrawal(
            @AuthenticationPrincipal AppPrincipal principal,
            @RequestHeader("Idempotency-Key")
            String idempotencyKey,
            @Valid @RequestBody
            CreateWithdrawalRequest request
    ) {
        return ResponseUtils.success(
                withdrawalService.createWithdrawal(
                        principal.subjectId(),
                        request.amount(),
                        idempotencyKey
                )
        );
    }

    @GetMapping
    @Operation(summary = "Xem lịch sử rút tiền")
    public ResponseEntity<ApiResponse<
            PagedData<WithdrawalResponse>>> getWithdrawals(
            @AuthenticationPrincipal AppPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                withdrawalService.getWithdrawals(
                        principal.subjectId(),
                        page,
                        size
                )
        );
    }

    @GetMapping("/{withdrawalId}")
    @Operation(summary = "Xem chi tiết yêu cầu rút tiền")
    public ResponseEntity<ApiResponse<
            WithdrawalResponse>> getWithdrawal(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long withdrawalId
    ) {
        return ResponseUtils.success(
                withdrawalService.getWithdrawal(
                        principal.subjectId(),
                        withdrawalId
                )
        );
    }

}
