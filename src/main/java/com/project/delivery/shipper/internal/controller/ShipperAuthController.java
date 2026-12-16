package com.project.delivery.shipper.internal.controller;

import com.project.delivery.auth.api.dto.request.LogoutRequest;
import com.project.delivery.auth.api.dto.request.RefreshTokenRequest;
import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.shipper.api.dto.request.ResendOtpRequest;
import com.project.delivery.shipper.api.dto.request.ShipperForgotPasswordRequest;
import com.project.delivery.shipper.api.dto.request.ShipperLoginRequest;
import com.project.delivery.shipper.api.dto.request.ShipperRegisterRequest;
import com.project.delivery.shipper.api.dto.request.ShipperResetPasswordRequest;
import com.project.delivery.shipper.api.dto.request.ShipperVerifyPasswordResetOtpRequest;
import com.project.delivery.shipper.api.dto.request.VerifyOtpRequest;
import com.project.delivery.shipper.api.dto.response.RegisterOtpResponse;
import com.project.delivery.shipper.api.dto.response.ShipperPasswordResetTokenResponse;
import com.project.delivery.shipper.api.service.ShipperLoginService;
import com.project.delivery.shipper.api.service.ShipperPasswordService;
import com.project.delivery.shipper.api.service.ShipperRegistrationService;
import com.project.delivery.shipper.api.service.ShipperSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;

@RestController
@RequestMapping("/shipper/auth")
@RequiredArgsConstructor
@Tag(name = "Xác thực shipper", description = "API đăng ký tài khoản shipper và xác thực OTP")
public class ShipperAuthController {
    private final ShipperRegistrationService shipperRegistrationService;
    private final ShipperLoginService shipperLoginService;
    private final ShipperSessionService shipperSessionService;
    private final ShipperPasswordService shipperPasswordService;

    @PostMapping("/register")
    @Operation(
            summary = "Đăng ký tài khoản shipper",
            description = "Tạo phiên đăng ký shipper, lưu thông tin chờ xác thực vào Redis và gửi mã OTP qua email. "
                    + "Thông tin hồ sơ/KYC sẽ được bổ sung sau khi xác thực OTP."
    )
    public ResponseEntity<ApiResponse<RegisterOtpResponse>> register(
            @Valid @RequestBody ShipperRegisterRequest request,
            Locale locale
    ) {
        return ResponseUtils.success(
                shipperRegistrationService.register(
                        request,
                        locale
                )
        );
    }

    @PostMapping("/verify-otp")
    @Operation(
            summary = "Xác thực OTP đăng ký shipper",
            description = "Xác thực OTP, tạo tài khoản shipper với access ACTIVE và onboarding PENDING_PROFILE, "
                    + "sau đó xóa dữ liệu chờ xác thực trong Redis. Shipper cần đăng nhập sau khi đăng ký thành công."
    )
    public ResponseEntity<ApiResponse<Void>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        shipperRegistrationService.verifyOtp(request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/resend-otp")
    @Operation(
            summary = "Gửi lại OTP đăng ký shipper",
            description = "Sinh và gửi OTP mới cho phiên đăng ký shipper đang tồn tại "
                    + "nếu đã hết thời gian chờ gửi lại và chưa vượt quá giới hạn gửi lại."
    )
    public ResponseEntity<ApiResponse<RegisterOtpResponse>> resendOtp(
            @Valid @RequestBody ResendOtpRequest request,
            Locale locale
    ) {
        return ResponseUtils.success(
                shipperRegistrationService.resendOtp(
                        request,
                        locale
                )
        );
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập tài khoản shipper")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody ShipperLoginRequest request
    ) {
        return ResponseUtils.success(
                shipperLoginService.login(request)
        );
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Làm mới token shipper")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseUtils.success(
                shipperSessionService.rotate(request.refreshToken())
        );
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Gửi OTP quên mật khẩu shipper")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ShipperForgotPasswordRequest request,
            Locale locale
    ) {
        shipperPasswordService.requestResetOtp(request, locale);
        return ResponseUtils.success(null);
    }

    @PostMapping("/verify-reset-otp")
    @Operation(summary = "Xác thực OTP đặt lại mật khẩu shipper")
    public ResponseEntity<ApiResponse<ShipperPasswordResetTokenResponse>> verifyResetOtp(
            @Valid @RequestBody ShipperVerifyPasswordResetOtpRequest request
    ) {
        return ResponseUtils.success(
                shipperPasswordService.verifyResetOtp(request)
        );
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu shipper")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ShipperResetPasswordRequest request
    ) {
        shipperPasswordService.resetPassword(request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất tài khoản shipper")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody LogoutRequest request) {
        shipperSessionService.revoke(request.refreshToken());
        return ResponseUtils.success(null);
    }

}
