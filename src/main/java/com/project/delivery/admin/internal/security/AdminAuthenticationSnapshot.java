package com.project.delivery.admin.internal.security;

import java.util.Set;

public record AdminAuthenticationSnapshot(
        Long id,
        String email,
        String password,
        Set<String> roles,
        boolean active
) {
}
