package com.project.delivery.admin.api.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;

public interface AdminSessionService {

    AuthTokenResponse create(Long adminId);

    AuthTokenResponse rotate(String refreshToken);

    void revoke(String refreshToken);

    void revokeAll(Long adminId);
}
