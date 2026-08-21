package com.project.order_and_delivery_management.core.model;

import java.time.Instant;

public record PresignedObjectUrl(
        String url,
        Instant expiresAt
) {
}