package com.project.delivery.customer.internal.security;

import com.project.delivery.core.constant.AccountStatus;

public record CustomerAuthenticationSnapshot(
        Long id,
        String email,
        String password,
        AccountStatus accountStatus
) {
}
