package com.project.delivery.auth.api.model;

import java.util.Objects;
import java.util.Set;

public record AccountTokenData(
        Long accountId,
        Set<String> roles
) {
    public AccountTokenData {
        Objects.requireNonNull(accountId, "accountId is required");
        roles = Set.copyOf(
                Objects.requireNonNull(roles, "roles is required")
        );
    }
}