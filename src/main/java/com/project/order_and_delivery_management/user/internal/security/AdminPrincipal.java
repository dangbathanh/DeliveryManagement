package com.project.order_and_delivery_management.user.internal.security;

import java.util.List;
import java.util.Set;

public record AdminPrincipal(
        Long id,
        String email,
        String password,
        Set<String> roles,
        boolean active
) {
}