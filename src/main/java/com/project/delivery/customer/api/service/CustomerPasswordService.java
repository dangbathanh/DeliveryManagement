package com.project.delivery.customer.api.service;

import com.project.delivery.customer.api.dto.request.CustomerForgotPasswordRequest;
import com.project.delivery.customer.api.dto.request.CustomerResetPasswordRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyPasswordResetOtpRequest;
import com.project.delivery.customer.api.dto.response.CustomerPasswordResetTokenResponse;

import java.util.Locale;

public interface CustomerPasswordService {

    void requestResetOtp(
            CustomerForgotPasswordRequest request,
            Locale locale
    );

    CustomerPasswordResetTokenResponse verifyResetOtp(
            CustomerVerifyPasswordResetOtpRequest request
    );

    void resetPassword(CustomerResetPasswordRequest request);
}
