package com.project.order_and_delivery_management.user.internal.model;

import java.util.Set;

public record AccountTokenData(
        Long accountId,
        Set<String> roles,
        String accountStatus
) {
}