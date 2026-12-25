package com.project.delivery.admin.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.customer.api.dto.response.CustomerAccountSummaryResponse;
import com.project.delivery.customer.api.service.CustomerAccountSearchService;
import com.project.delivery.shipper.api.dto.response.ShipperAccountSummaryResponse;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.service.ShipperAccountSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/accounts")
@RequiredArgsConstructor
@Tag(name = "Admin Account Search", description = "API tìm tài khoản Customer/Shipper")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')")
public class AdminAccountSearchController {

    private final CustomerAccountSearchService customerAccountSearchService;
    private final ShipperAccountSearchService shipperAccountSearchService;

    @GetMapping("/customers")
    @Operation(summary = "Tìm Customer theo username, số điện thoại hoặc email")
    public ResponseEntity<ApiResponse<PagedData<CustomerAccountSummaryResponse>>> searchCustomers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(customerAccountSearchService.search(keyword, status, page, size));
    }

    @GetMapping("/shippers")
    @Operation(summary = "Tìm Shipper theo họ tên, số điện thoại, email hoặc biển số")
    public ResponseEntity<ApiResponse<PagedData<ShipperAccountSummaryResponse>>> searchShippers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ShipperAccessStatus status,
            @RequestParam(required = false) ShipperOnboardingStatus onboardingStatus,
            @RequestParam(required = false) ShipperOnlineStatus onlineStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(shipperAccountSearchService.search(
                keyword,
                status,
                onboardingStatus,
                onlineStatus,
                page,
                size
        ));
    }
}
