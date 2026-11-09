package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.request.ShipperForgotPasswordRequest;
import com.project.delivery.shipper.api.dto.request.ShipperResetPasswordRequest;
import com.project.delivery.shipper.api.dto.request.ShipperVerifyPasswordResetOtpRequest;
import com.project.delivery.shipper.api.dto.response.ShipperPasswordResetTokenResponse;

import java.util.Locale;

public interface ShipperPasswordService {

    void requestResetOtp(
            ShipperForgotPasswordRequest request,
            Locale locale
    );

    ShipperPasswordResetTokenResponse verifyResetOtp(
            ShipperVerifyPasswordResetOtpRequest request
    );

    void resetPassword(ShipperResetPasswordRequest request);
}