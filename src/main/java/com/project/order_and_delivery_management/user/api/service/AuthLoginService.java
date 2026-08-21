package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.user.api.dto.request.AdminLoginRequest;
import com.project.order_and_delivery_management.user.api.dto.request.CustomerLoginRequest;
import com.project.order_and_delivery_management.user.api.dto.request.ShipperLoginRequest;
import com.project.order_and_delivery_management.user.api.dto.response.AuthTokenResponse;

public interface AuthLoginService {

    AuthTokenResponse loginCustomer(CustomerLoginRequest request);

    AuthTokenResponse loginShipper(ShipperLoginRequest request);

    AuthTokenResponse loginAdmin(AdminLoginRequest request);
}