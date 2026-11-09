package com.project.delivery.customer.internal.controller;

import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.customer.api.dto.request.CreateCustomerAddressRequest;
import com.project.delivery.customer.api.dto.request.UpdateCustomerAddressRequest;
import com.project.delivery.customer.api.dto.response.CustomerAddressResponse;
import com.project.delivery.customer.api.service.CustomerAddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/customer/addresses")
@RequiredArgsConstructor
@Tag(name = "Customer Address", description = "API quản lý địa chỉ Customer")
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_CUSTOMER')")
public class CustomerAddressController {

    private final CustomerAddressService customerAddressService;

    @GetMapping
    @Operation(summary = "Lấy danh sách địa chỉ Customer")
    public ResponseEntity<ApiResponse<List<CustomerAddressResponse>>> getAddresses(
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                customerAddressService.getAddresses(principal.subjectId())
        );
    }

    @PostMapping
    @Operation(summary = "Tạo địa chỉ Customer")
    public ResponseEntity<ApiResponse<CustomerAddressResponse>> createAddress(
            @AuthenticationPrincipal AppPrincipal principal,
            @Valid @RequestBody CreateCustomerAddressRequest request
    ) {
        return ResponseUtils.success(
                customerAddressService.createAddress(principal.subjectId(), request)
        );
    }

    @PutMapping("/{addressId}")
    @Operation(summary = "Cập nhật địa chỉ Customer")
    public ResponseEntity<ApiResponse<CustomerAddressResponse>> updateAddress(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long addressId,
            @Valid @RequestBody UpdateCustomerAddressRequest request
    ) {
        return ResponseUtils.success(
                customerAddressService.updateAddress(principal.subjectId(), addressId, request)
        );
    }

    @PostMapping("/{addressId}/set-default")
    @Operation(summary = "Đặt địa chỉ mặc định")
    public ResponseEntity<ApiResponse<CustomerAddressResponse>> setDefaultAddress(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long addressId
    ) {
        return ResponseUtils.success(
                customerAddressService.setDefaultAddress(principal.subjectId(), addressId)
        );
    }

    @DeleteMapping("/{addressId}")
    @Operation(summary = "Xóa địa chỉ Customer")
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long addressId
    ) {
        customerAddressService.deleteAddress(principal.subjectId(), addressId);
        return ResponseUtils.success(null);
    }
}
