package com.project.delivery.auth.internal.model;

import java.time.Instant;
import java.util.UUID;

public record RefreshTokenSession(
        UUID sid,
        UUID jti,
        Instant authenticatedAt,
        Instant issuedAt
) {
}
