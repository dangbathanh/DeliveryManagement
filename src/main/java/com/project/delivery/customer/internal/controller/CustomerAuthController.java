package com.project.delivery.customer.internal.controller;

import com.project.delivery.auth.api.dto.request.LogoutRequest;
import com.project.delivery.auth.api.dto.request.RefreshTokenRequest;
import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.customer.api.dto.request.CustomerLoginRequest;
import com.project.delivery.customer.api.dto.request.CustomerForgotPasswordRequest;
import com.project.delivery.customer.api.dto.request.CustomerRegisterRequest;
import com.project.delivery.customer.api.dto.request.CustomerResetPasswordRequest;
import com.project.delivery.customer.api.dto.request.CustomerResendRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyPasswordResetOtpRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.response.CustomerPasswordResetTokenResponse;
import com.project.delivery.customer.api.dto.response.CustomerRegistrationOtpResponse;
import com.project.delivery.customer.api.service.CustomerLoginService;
import com.project.delivery.customer.api.service.CustomerPasswordService;
import com.project.delivery.customer.api.service.CustomerRegistrationService;
import com.project.delivery.customer.api.service.CustomerSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;

@RestController
@RequestMapping("/customer/auth")
@RequiredArgsConstructor
@Tag(name = "Customer Auth", description = "Customer đăng kí và xác thực OTP")
public class CustomerAuthController {
    private final CustomerRegistrationService customerRegistrationService;
    private final CustomerLoginService customerLoginService;
    private final CustomerPasswordService customerPasswordService;
    private final CustomerSessionService customerSessionService;

    @PostMapping("/register")
    @Operation(
            summary = "Đăng ký tài khoản khách hàng",
            description = "Tạo phiên đăng ký khách hàng, lưu thông tin chờ xác thực vào Redis và gửi mã OTP qua email."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Đã gửi OTP hoặc trả về phiên OTP đang tồn tại"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Dữ liệu không hợp lệ, email/số điện thoại đã tồn tại hoặc phiên OTP vẫn còn hiệu lực"
            )
    })
    public ResponseEntity<ApiResponse<CustomerRegistrationOtpResponse>> register(
            @Valid @RequestBody CustomerRegisterRequest request,
            Locale locale
    ) {
        return ResponseUtils.success(
                customerRegistrationService.register(
                        request,
                        locale
                )
        );
    }

    @PostMapping("/verify-otp")
    @Operation(
            summary = "Xác thực OTP đăng ký khách hàng",
            description = "Xác thực OTP, tạo tài khoản khách hàng với trạng thái ACTIVE và xóa dữ liệu chờ xác thực trong Redis. "
                    + "Khách hàng cần đăng nhập sau khi đăng ký thành công."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Xác thực OTP thành công"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "OTP hết hạn, OTP sai, bị chặn do nhập sai quá số lần hoặc tài khoản đã tồn tại"
            )
    })
    public ResponseEntity<ApiResponse<Void>> verifyOtp(
            @Valid @RequestBody CustomerVerifyRegistrationOtpRequest request
    ) {
        customerRegistrationService.verifyOtp(request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/resend-otp")
    @Operation(
            summary = "Gửi lại OTP đăng ký khách hàng",
            description = "Sinh và gửi OTP mới cho phiên đăng ký đang tồn tại nếu đã hết thời gian chờ gửi lại và chưa vượt quá giới hạn gửi lại."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Gửi lại OTP thành công"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Không tìm thấy phiên đăng ký, chưa hết thời gian chờ gửi lại hoặc đã vượt quá giới hạn gửi lại"
            )
    })
    public ResponseEntity<ApiResponse<CustomerRegistrationOtpResponse>> resendOtp(
            @Valid @RequestBody CustomerResendRegistrationOtpRequest request,
            Locale locale
    ) {
        return ResponseUtils.success(
                customerRegistrationService.resendOtp(
                        request,
                        locale
                )
        );
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập tài khoản khách hàng")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody CustomerLoginRequest request
    ) {
        return ResponseUtils.success(
                customerLoginService.login(request)
        );
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Làm mới token khách hàng")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseUtils.success(
                customerSessionService.rotate(request.refreshToken())
        );
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Gửi OTP quên mật khẩu khách hàng")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody CustomerForgotPasswordRequest request,
            Locale locale
    ) {
        customerPasswordService.requestResetOtp(request, locale);
        return ResponseUtils.success(null);
    }

    @PostMapping("/verify-reset-otp")
    @Operation(summary = "Xác thực OTP đặt lại mật khẩu khách hàng")
    public ResponseEntity<ApiResponse<CustomerPasswordResetTokenResponse>> verifyResetOtp(
            @Valid @RequestBody CustomerVerifyPasswordResetOtpRequest request
    ) {
        return ResponseUtils.success(
                customerPasswordService.verifyResetOtp(request)
        );
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu khách hàng")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody CustomerResetPasswordRequest request
    ) {
        customerPasswordService.resetPassword(request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất tài khoản khách hàng")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody LogoutRequest request) {
        customerSessionService.revoke(request.refreshToken());
        return ResponseUtils.success(null);
    }

}
