package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.user.api.dto.request.CustomerRegisterRequest;
import com.project.order_and_delivery_management.user.api.dto.request.ResendOtpRequest;
import com.project.order_and_delivery_management.user.api.dto.request.ShipperRegisterRequest;
import com.project.order_and_delivery_management.user.api.dto.request.VerifyOtpRequest;
import com.project.order_and_delivery_management.user.api.dto.response.AuthTokenResponse;
import com.project.order_and_delivery_management.user.api.dto.response.RegisterOtpResponse;

public interface AuthRegisterService {
    RegisterOtpResponse registerCustomer(CustomerRegisterRequest request);

    RegisterOtpResponse registerShipper(ShipperRegisterRequest request);

    AuthTokenResponse verifyOtp(VerifyOtpRequest request);

    RegisterOtpResponse resendOtp(ResendOtpRequest request);
}