package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;

import java.util.Set;
import java.util.UUID;

public record JwtClaims(
        Long subjectId,
        AccountType accountType,
        Set<String> roles,
        UUID jti
) {
}