package com.project.delivery.admin.internal.controller;

import com.project.delivery.admin.api.dto.request.AdminLoginRequest;
import com.project.delivery.admin.api.service.AdminLoginService;
import com.project.delivery.admin.api.service.AdminSessionService;
import com.project.delivery.auth.api.dto.request.LogoutRequest;
import com.project.delivery.auth.api.dto.request.RefreshTokenRequest;
import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.ResponseUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/auth")
@RequiredArgsConstructor
@Tag(
        name = "Admin Auth",
        description = "API xác thực tài khoản quản trị"
)
public class AdminAuthController {

    private final AdminLoginService adminLoginService;
    private final AdminSessionService adminSessionService;

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập tài khoản quản trị")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody AdminLoginRequest request
    ) {
        return ResponseUtils.success(adminLoginService.login(request));
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Làm mới token quản trị")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseUtils.success(adminSessionService.rotate(request.refreshToken()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất tài khoản quản trị")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody LogoutRequest request) {
        adminSessionService.revoke(request.refreshToken());
        return ResponseUtils.success(null);
    }
}
