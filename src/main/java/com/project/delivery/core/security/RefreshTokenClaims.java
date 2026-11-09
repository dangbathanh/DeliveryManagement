package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;

import java.time.Instant;
import java.util.UUID;

public record RefreshTokenClaims(
        Long subjectId,
        AccountType accountType,
        UUID sessionId,
        UUID jti,
        Instant issuedAt,
        Instant expiresAt
) {
}