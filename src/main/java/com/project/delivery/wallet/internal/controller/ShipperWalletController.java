package com.project.delivery.wallet.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.wallet.api.dto.response.ShipperWalletBalanceResponse;
import com.project.delivery.wallet.api.dto.response.ShipperWalletEntryResponse;
import com.project.delivery.wallet.api.service.ShipperWalletQueryService;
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
@RequestMapping("/shipper/wallet")
@RequiredArgsConstructor
@Tag(
        name = "Shipper Wallet",
        description = "API xem số dư và lịch sử ví Shipper"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperWalletController {

    private final ShipperWalletQueryService walletQueryService;

    @GetMapping
    @Operation(summary = "Shipper xem số dư ví")
    public ResponseEntity<ApiResponse<
            ShipperWalletBalanceResponse>> getBalance(
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                walletQueryService.getBalance(
                        principal.subjectId()
                )
        );
    }

    @GetMapping("/entries")
    @Operation(summary = "Shipper xem lịch sử biến động ví")
    public ResponseEntity<ApiResponse<
            PagedData<ShipperWalletEntryResponse>>> getEntries(
            @AuthenticationPrincipal AppPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                walletQueryService.getEntries(
                        principal.subjectId(),
                        page,
                        size
                )
        );
    }
}
