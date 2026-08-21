package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.user.api.dto.response.AuthTokenResponse;

import java.util.Set;

public interface AuthTokenService {

    AuthTokenResponse createSession(
            AuthDomain domain,
            Long accountId,
            Set<String> roles,
            String accountStatus
    );

    AuthTokenResponse rotate(
            AuthDomain expectedDomain,
            String refreshToken
    );

    void revoke(AuthDomain expectedDomain, String refreshToken);

    void revokeAll(
            AuthDomain domain,
            Long accountId
    );
}
