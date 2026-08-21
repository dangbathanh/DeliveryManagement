package com.project.order_and_delivery_management.user.internal.security;

import com.project.order_and_delivery_management.core.constant.AccountStatus;

public record ShipperPrincipal(
        Long id,
        String phoneNumber,
        String password,
        String fullName,
        AccountStatus accountStatus
) {}
