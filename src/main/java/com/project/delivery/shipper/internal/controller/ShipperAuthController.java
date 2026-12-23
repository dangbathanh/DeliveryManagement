package com.project.delivery.shipper.internal.controller;

import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.shipper.api.dto.request.ResendOtpRequest;
import com.project.delivery.shipper.api.dto.request.ShipperRegisterRequest;
import com.project.delivery.shipper.api.dto.request.VerifyOtpRequest;
import com.project.delivery.shipper.api.dto.response.RegisterOtpResponse;
import com.project.delivery.shipper.api.service.ShipperRegistrationService;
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
            description = "Xác thực OTP, đặt mật khẩu, tạo tài khoản shipper với access ACTIVE và onboarding PENDING_PROFILE, "
                    + "sau đó xóa dữ liệu chờ xác thực trong Redis. "
                    + "Shipper đăng nhập bằng số điện thoại trên trang Keycloak sau khi đăng ký thành công."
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
}
