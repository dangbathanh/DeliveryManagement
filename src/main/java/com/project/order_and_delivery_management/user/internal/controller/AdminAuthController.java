package com.project.order_and_delivery_management.user.internal.controller;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.user.api.dto.request.*;
import com.project.order_and_delivery_management.user.api.dto.response.AuthTokenResponse;
import com.project.order_and_delivery_management.user.api.dto.response.PasswordResetTokenResponse;
import com.project.order_and_delivery_management.user.api.service.AuthLoginService;
import com.project.order_and_delivery_management.user.api.service.AuthPasswordService;
import com.project.order_and_delivery_management.user.api.service.AuthTokenService;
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

    private final AuthLoginService authLoginService;
    private final AuthTokenService authTokenService;
    private final AuthPasswordService authPasswordService;

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập tài khoản quản trị")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody AdminLoginRequest request
    ) {
        return ResponseUtils.success(
                authLoginService.loginAdmin(request)
        );
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Làm mới token quản trị")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseUtils.success(
                authTokenService.rotate(
                        AuthDomain.ADMIN,
                        request.refreshToken()
                )
        );
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Gửi OTP quên mật khẩu Admin")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authPasswordService.requestResetOtp(AuthDomain.ADMIN, request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/verify-reset-otp")
    @Operation(summary = "Xác thực OTP đặt lại mật khẩu Admin")
    public ResponseEntity<ApiResponse<PasswordResetTokenResponse>> verifyResetOtp(
            @Valid @RequestBody VerifyPasswordResetOtpRequest request
    ) {
        return ResponseUtils.success(authPasswordService.verifyResetOtp(AuthDomain.ADMIN, request));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu Admin")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authPasswordService.resetPassword(AuthDomain.ADMIN, request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất tài khoản quản trị")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody LogoutRequest request) {
        authTokenService.revoke(AuthDomain.ADMIN, request.refreshToken());
        return ResponseUtils.success(null);
    }

}