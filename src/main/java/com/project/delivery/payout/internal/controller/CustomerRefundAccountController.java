package com.project.delivery.payout.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.payout.api.dto.request.UpdateCustomerRefundAccountRequest;
import com.project.delivery.payout.api.dto.response.CustomerRefundAccountResponse;
import com.project.delivery.payout.api.service.CustomerRefundAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customer/refund-account")
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
@Tag(
        name = "Customer Refund Account",
        description = "Customer quản lý tài khoản nhận hoàn tiền"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class CustomerRefundAccountController {

    private final CustomerRefundAccountService accountService;

    @GetMapping
    @Operation(summary = "Xem tài khoản nhận hoàn hiện hành")
    public ResponseEntity<ApiResponse<
            CustomerRefundAccountResponse>> getAccount(
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                accountService.getAccount(
                        principal.subjectId()
                )
        );
    }

    @PutMapping
    @Operation(summary = "Tạo hoặc thay thế tài khoản nhận hoàn")
    public ResponseEntity<ApiResponse<
            CustomerRefundAccountResponse>> replaceAccount(
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody
            UpdateCustomerRefundAccountRequest request
    ) {
        return ResponseUtils.success(
                accountService.replaceAccount(
                        principal.subjectId(),
                        request
                )
        );
    }

    @DeleteMapping
    @Operation(summary = "Vô hiệu hóa tài khoản nhận hoàn")
    public ResponseEntity<ApiResponse<Void>> deactivateAccount(
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        accountService.deactivateAccount(
                principal.subjectId()
        );

        return ResponseUtils.success(null);
    }
}
