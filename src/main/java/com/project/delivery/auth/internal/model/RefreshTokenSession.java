package com.project.delivery.auth.internal.model;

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
