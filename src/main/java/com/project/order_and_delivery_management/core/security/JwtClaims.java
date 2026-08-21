package com.project.order_and_delivery_management.core.security;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.JwtTokenType;

import java.security.Principal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record JwtClaims(
        Long subjectId,
        AuthDomain domain,
        Set<String> roles,
        UUID jti
) implements Principal {

    @Override
    public String getName() {
        return subjectId.toString();
    }
}