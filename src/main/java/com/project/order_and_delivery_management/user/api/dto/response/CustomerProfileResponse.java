package com.project.order_and_delivery_management.user.api.dto.response;

import com.project.order_and_delivery_management.core.constant.AccountStatus;

import java.time.Instant;
import java.time.LocalDate;

public record CustomerProfileResponse(
        Long id,
        String username,
        String email,
        String phoneNumber,
        LocalDate dateOfBirth,
        AccountStatus accountStatus,
        Instant createdAt
) {
}