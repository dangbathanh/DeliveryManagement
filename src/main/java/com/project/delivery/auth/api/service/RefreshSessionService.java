package com.project.delivery.auth.api.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.core.constant.AccountType;

public interface RefreshSessionService {

    AuthTokenResponse createSession(
            AccountType accountType,
            AccountTokenData accountTokenData
    );

    RefreshTokenAccountData getAccountFromRefreshToken(
            AccountType expectedAccountType,
            String refreshToken
    );

    AuthTokenResponse rotateSession(
            AccountType expectedAccountType,
            String refreshToken,
            AccountTokenData accountTokenData
    );

    void revokeSession(
            AccountType expectedAccountType,
            String refreshToken
    );

    void revokeAllSessions(
            AccountType accountType,
            Long accountId
    );
}
