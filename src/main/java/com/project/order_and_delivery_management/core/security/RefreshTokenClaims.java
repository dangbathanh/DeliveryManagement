package com.project.order_and_delivery_management.core.security;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.JwtTokenType;

import java.time.Instant;
import java.util.UUID;

public record RefreshTokenClaims(
        Long subjectId,
        AuthDomain domain,
        UUID sessionId,
        UUID jti,
        Instant issuedAt,
        Instant expiresAt
) {
}