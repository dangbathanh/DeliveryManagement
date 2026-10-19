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
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/customer/auth")
@RequiredArgsConstructor
@Tag(name = "Customer Auth", description = "Customer đăng kí và xác thực OTP")
public class CustomerAuthController {
    private final AuthRegisterService authRegisterService;
    private final AuthLoginService authLoginService;
    private final AuthTokenService authTokenService;
    private final AuthPasswordService authPasswordService;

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
    public ResponseEntity<ApiResponse<RegisterOtpResponse>> register(@Valid @RequestBody CustomerRegisterRequest request) {
        return ResponseUtils.success(authRegisterService.registerCustomer(request));
    }

    @PostMapping("/verify-otp")
    @Operation(
            summary = "Xác thực OTP đăng ký khách hàng",
            description = "Xác thực OTP, tạo tài khoản khách hàng với trạng thái ACTIVE, xóa dữ liệu chờ xác thực trong Redis và trả về JWT."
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
    public ResponseEntity<ApiResponse<AuthTokenResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ResponseUtils.success(
                authRegisterService.verifyOtp(
                        AuthDomain.CUSTOMER,
                        request
                )
        );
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
    public ResponseEntity<ApiResponse<RegisterOtpResponse>> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        return ResponseUtils.success(
                authRegisterService.resendOtp(
                        AuthDomain.CUSTOMER,
                        request
                )
        );
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập tài khoản khách hàng")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody CustomerLoginRequest request
    ) {
        return ResponseUtils.success(
                authLoginService.loginCustomer(request)
        );
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Làm mới token khách hàng")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseUtils.success(
                authTokenService.rotate(
                        AuthDomain.CUSTOMER,
                        request.refreshToken()
                )
        );
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Gửi OTP quên mật khẩu khách hàng")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authPasswordService.requestResetOtp(AuthDomain.CUSTOMER, request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/verify-reset-otp")
    @Operation(summary = "Xác thực OTP đặt lại mật khẩu khách hàng")
    public ResponseEntity<ApiResponse<PasswordResetTokenResponse>> verifyResetOtp(
            @Valid @RequestBody VerifyPasswordResetOtpRequest request
    ) {
        return ResponseUtils.success(authPasswordService.verifyResetOtp(AuthDomain.CUSTOMER, request));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu khách hàng")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authPasswordService.resetPassword(AuthDomain.CUSTOMER, request);
        return ResponseUtils.success(null);
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất tài khoản khách hàng")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody LogoutRequest request) {
        authTokenService.revoke(AuthDomain.CUSTOMER, request.refreshToken());
        return ResponseUtils.success(null);
    }

}
