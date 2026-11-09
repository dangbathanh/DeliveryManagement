package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;

import java.security.Principal;
import java.util.Set;

public record AppPrincipal(
        Long subjectId,
        AccountType accountType,
        Set<String> roles
) implements Principal {

    public AppPrincipal {
        if (subjectId == null || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Principal subject ID must be greater than zero"
            );
        }

        if (accountType == null) {
            throw new IllegalArgumentException(
                    "Principal account type is required"
            );
        }

        if (roles == null) {
            throw new IllegalArgumentException(
                    "Principal roles are required"
            );
        }

        roles = Set.copyOf(roles);
    }

    @Override
    public String getName() {
        return accountType.name() + ":" + subjectId;
    }
}