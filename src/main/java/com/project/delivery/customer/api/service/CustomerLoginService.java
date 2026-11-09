package com.project.delivery.customer.api.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.customer.api.dto.request.CustomerLoginRequest;

public interface CustomerLoginService {

    AuthTokenResponse login(CustomerLoginRequest request);
}
