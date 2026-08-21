package com.project.order_and_delivery_management.user.internal.model;

import java.time.Instant;

public record PasswordResetAuthorization(
        Long accountId,
        String email,
        Instant issuedAt
) {
}