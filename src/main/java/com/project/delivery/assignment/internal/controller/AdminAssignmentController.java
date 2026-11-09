package com.project.delivery.assignment.internal.controller;

import com.project.delivery.assignment.api.dto.request.AdminManualAssignmentRequest;
import com.project.delivery.assignment.api.dto.response.AdminManualAssignmentResponse;
import com.project.delivery.assignment.api.service.AdminAssignmentService;
import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.ResponseUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/orders")
@RequiredArgsConstructor
@Tag(
        name = "Admin Assignment",
        description = "API điều phối Shipper thủ công"
)
@SecurityRequirement(
        name = OpenAPIConfig.SECURITY_SCHEME_NAME
)
@PreAuthorize(
        "hasAuthority('ACCOUNT_ADMIN') and hasRole('ADMIN')"
)
public class AdminAssignmentController {

    private final AdminAssignmentService assignmentService;

    @PostMapping("/{orderId}/manual-assignment")
    @Operation(
            summary = "Admin phân công hoặc đổi Shipper trước pickup"
    )
    public ResponseEntity<ApiResponse<
            AdminManualAssignmentResponse>> assignManually(
            @PathVariable Long orderId,
            @Valid @RequestBody
            AdminManualAssignmentRequest request
    ) {
        return ResponseUtils.success(
                assignmentService.assignManually(
                        orderId,
                        request
                )
        );
    }
}