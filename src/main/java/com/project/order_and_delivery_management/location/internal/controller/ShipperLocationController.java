package com.project.order_and_delivery_management.location.internal.controller;

import com.project.order_and_delivery_management.core.config.OpenAPIConfig;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.location.api.dto.request.UpdateShipperLocationRequest;
import com.project.order_and_delivery_management.location.api.dto.response.ShipperLocationResponse;
import com.project.order_and_delivery_management.location.internal.service.ShipperLocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/shipper/location")
@RequiredArgsConstructor
@Tag(
        name = "Shipper Location",
        description = "API cập nhật vị trí nhận đơn của Shipper"
)
@SecurityRequirement(
        name = OpenAPIConfig.SECURITY_SCHEME_NAME
)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperLocationController {

    private final ShipperLocationService shipperLocationService;

    @PutMapping
    @Operation(summary = "Cập nhật vị trí nhận đơn hiện tại")
    public ResponseEntity<ApiResponse<ShipperLocationResponse>> updateLocation(
            @AuthenticationPrincipal JwtClaims principal,
            @Valid @RequestBody UpdateShipperLocationRequest request
    ) {
        return ResponseUtils.success(
                shipperLocationService.updateLocation(
                        principal.domain(),
                        principal.subjectId(),
                        request
                )
        );
    }
}