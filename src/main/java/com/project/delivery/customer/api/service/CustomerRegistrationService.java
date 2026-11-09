package com.project.delivery.customer.api.service;

import com.project.delivery.customer.api.dto.request.CustomerRegisterRequest;
import com.project.delivery.customer.api.dto.request.CustomerResendRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.response.CustomerRegistrationOtpResponse;

import java.util.Locale;

public interface CustomerRegistrationService {

    CustomerRegistrationOtpResponse register(
            CustomerRegisterRequest request,
            Locale locale
    );

    void verifyOtp(
            CustomerVerifyRegistrationOtpRequest request
    );

    CustomerRegistrationOtpResponse resendOtp(
            CustomerResendRegistrationOtpRequest request,
            Locale locale
    );
}
