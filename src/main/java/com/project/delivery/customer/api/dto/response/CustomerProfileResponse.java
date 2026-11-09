package com.project.delivery.customer.api.dto.response;

import com.project.delivery.core.constant.AccountStatus;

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
