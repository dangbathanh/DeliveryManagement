package com.project.delivery.core.model;

import java.time.Instant;

public record PresignedObjectUrl(
        String url,
        Instant expiresAt
) {
}