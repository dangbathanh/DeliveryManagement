package com.project.order_and_delivery_management.core.util;

import com.project.order_and_delivery_management.core.constant.AuthDomain;

import java.util.UUID;

public final class AuthRedisKeyFactory {

    private AuthRedisKeyFactory() {
    }

    public static String session(
            AuthDomain domain,
            Long accountId
    ) {
        return domain.redisPrefix()
                + ":session:"
                + accountId;
    }

    public static String passwordReset(
            AuthDomain domain,
            String email
    ) {
        return domain.redisPrefix()
                + ":password-reset:"
                + email;
    }

    public static String passwordResetToken(
            AuthDomain domain,
            String tokenHash
    ) {
        return domain.redisPrefix()
                + ":password-reset-token:"
                + tokenHash;
    }
}
