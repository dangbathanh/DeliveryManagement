package com.project.order_and_delivery_management.user.internal.security;

import com.project.order_and_delivery_management.core.constant.AccountStatus;

public record CustomerPrincipal(
        Long id,
        String email,
        String password,
        AccountStatus accountStatus
) {
}