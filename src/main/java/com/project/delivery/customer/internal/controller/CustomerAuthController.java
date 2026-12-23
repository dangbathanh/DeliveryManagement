package com.project.delivery.customer.internal.controller;

import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.ResponseUtils;
import com.project.delivery.customer.api.dto.request.CustomerRegisterRequest;
import com.project.delivery.customer.api.dto.request.CustomerResendRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.response.CustomerRegistrationOtpResponse;
import com.project.delivery.customer.api.service.CustomerRegistrationService;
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
            description = "Xác thực OTP, đặt mật khẩu, tạo tài khoản khách hàng với trạng thái ACTIVE "
                    + "và xóa dữ liệu chờ xác thực trong Redis. "
                    + "Khách hàng đăng nhập bằng email trên trang Keycloak sau khi đăng ký thành công."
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
}
