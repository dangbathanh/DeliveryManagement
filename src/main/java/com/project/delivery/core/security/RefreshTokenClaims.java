package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;

import java.util.UUID;

public record RefreshTokenClaims(
        Long subjectId,
        AccountType accountType,
        UUID sid,
        UUID jti
) {
}
