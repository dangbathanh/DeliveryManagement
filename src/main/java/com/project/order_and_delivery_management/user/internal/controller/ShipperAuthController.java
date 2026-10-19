package com.project.order_and_delivery_management.user.internal.controller;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import com.project.order_and_delivery_management.core.util.ResponseUtils;
import com.project.order_and_delivery_management.user.api.dto.request.*;
import com.project.order_and_delivery_management.user.api.dto.response.AuthTokenResponse;
import com.project.order_and_delivery_management.user.api.dto.response.PasswordResetTokenResponse;
import com.project.order_and_delivery_management.user.api.dto.response.RegisterOtpResponse;
import com.project.order_and_delivery_management.user.api.service.AuthLoginService;
import com.project.order_and_delivery_management.user.api.service.AuthPasswordService;
import com.project.order_and_delivery_management.user.api.service.AuthRegisterService;
import com.project.order_and_delivery_management.user.api.service.AuthTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/shipper/auth")
@RequiredArgsConstructor
@Tag(name = "Xác thực shipper", description = "API đăng ký tài khoản shipper và xác thực OTP")
public class ShipperAuthController {
    private final AuthRegisterService authRegisterService;
    private final AuthLoginService authLoginService;
    private final AuthTokenService authTokenService;
    private final AuthPasswordService authPasswordService;

    @PostMapping("/register")
    @Operation(
            summary = "Đăng ký tài khoản shipper",
            description = "Tạo phiên đăng ký shipper, lưu thông tin chờ xác thực vào Redis và gửi mã OTP qua email. Thông tin hồ sơ/KYC sẽ được bổ sung sau khi xác thực OTP."
    )
    public ResponseEntity<ApiResponse<RegisterOtpResponse>> register(@Valid @RequestBody ShipperRegisterRequest request) {
        return ResponseUtils.success(authRegisterService.registerShipper(request));
    }

    @PostMapping("/verify-otp")
    @Operation(
            summary = "Xác thực OTP đăng ký shipper",
            description = "Xác thực OTP, tạo tài khoản shipper với trạng thái PENDING_PROFILE, xóa dữ liệu chờ xác thực trong Redis và trả về JWT."
    )
    public ResponseEntity<ApiResponse<AuthTokenResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ResponseUtils.success(
                authRegisterService.verifyOtp(
                        AuthDomain.SHIPPER,
                        request
                )
        );
    }

    @PostMapping("/resend-otp")
    @Operation(
            summary = "Gửi lại OTP đăng ký shipper",
            description = "Sinh và gửi OTP mới cho phiên đăng ký shipper đang tồn tại nếu đã hết thời gian chờ gửi lại và chưa vượt quá giới hạn gửi lại."
    )
    public ResponseEntity<ApiResponse<RegisterOtpResponse>> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        return ResponseUtils.success(
                authRegisterService.resendOtp(
                        AuthDomain.SHIPPER,
                        request
                )
        );
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập tài khoản shipper")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody ShipperLoginRequest request
    ) {
        return ResponseUtils.success(
                authLoginService.loginShipper(request)
        );
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Làm mới token shipper")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseUtils.success(
                authTokenService.rotate(
                        AuthDomain.SHIPPER,
                        request.refreshToken()
                )
        );
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Gửi OTP quên mật khẩu shipper")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authPasswordService.requestResetOtp(AuthDomain.CUSTOMER, request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/verify-reset-otp")
    @Operation(summary = "Xác thực OTP đặt lại mật khẩu shipper")
    public ResponseEntity<ApiResponse<PasswordResetTokenResponse>> verifyResetOtp(
            @Valid @RequestBody VerifyPasswordResetOtpRequest request
    ) {
        return ResponseUtils.success(authPasswordService.verifyResetOtp(AuthDomain.CUSTOMER, request));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu shipper")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authPasswordService.resetPassword(AuthDomain.CUSTOMER, request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất tài khoản shipper")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody LogoutRequest request) {
        authTokenService.revoke(AuthDomain.SHIPPER, request.refreshToken());
        return ResponseUtils.success(null);
    }

}
