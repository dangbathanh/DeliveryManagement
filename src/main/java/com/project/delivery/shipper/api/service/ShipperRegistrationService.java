package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.request.ResendOtpRequest;
import com.project.delivery.shipper.api.dto.request.ShipperRegisterRequest;
import com.project.delivery.shipper.api.dto.request.VerifyOtpRequest;
import com.project.delivery.shipper.api.dto.response.RegisterOtpResponse;

import java.util.Locale;

public interface ShipperRegistrationService {

    RegisterOtpResponse register(
            ShipperRegisterRequest request,
            Locale locale
    );

    void verifyOtp(VerifyOtpRequest request);

    RegisterOtpResponse resendOtp(
            ResendOtpRequest request,
            Locale locale
    );
}
