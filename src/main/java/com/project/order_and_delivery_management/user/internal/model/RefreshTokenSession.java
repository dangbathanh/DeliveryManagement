package com.project.order_and_delivery_management.user.internal.model;

import java.time.Instant;
import java.util.UUID;

public record RefreshTokenSession(
        UUID sessionId,
        Long accountId,
        String refreshTokenHash,
        UUID jti,
        UUID parentId,
        Instant issuedAt
) {
}