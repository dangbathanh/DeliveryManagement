package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.user.api.dto.request.ForgotPasswordRequest;
import com.project.order_and_delivery_management.user.api.dto.request.ResetPasswordRequest;
import com.project.order_and_delivery_management.user.api.dto.request.VerifyPasswordResetOtpRequest;
import com.project.order_and_delivery_management.user.api.dto.response.PasswordResetTokenResponse;

public interface AuthPasswordService {

    void requestResetOtp(
            AuthDomain domain,
            ForgotPasswordRequest request
    );

    PasswordResetTokenResponse verifyResetOtp(
            AuthDomain domain,
            VerifyPasswordResetOtpRequest request
    );

    void resetPassword(
            AuthDomain domain,
            ResetPasswordRequest request
    );
}