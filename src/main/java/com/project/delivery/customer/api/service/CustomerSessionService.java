package com.project.delivery.customer.api.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;

public interface CustomerSessionService {

    AuthTokenResponse rotate(String refreshToken);

    void revoke(String refreshToken);
}
