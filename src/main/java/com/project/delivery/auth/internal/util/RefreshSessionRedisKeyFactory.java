package com.project.delivery.auth.internal.util;

import com.project.delivery.core.constant.AccountType;

public final class RefreshSessionRedisKeyFactory {

    private RefreshSessionRedisKeyFactory() {
    }

    public static String session(
            AccountType accountType,
            Long accountId
    ) {
        if (accountType == null) {
            throw new IllegalArgumentException(
                    "Account type must not be null"
            );
        }

        if (accountId == null || accountId <= 0) {
            throw new IllegalArgumentException(
                    "Account ID must be positive"
            );
        }

        String accountTypeSegment = switch (accountType) {
            case CUSTOMER -> "customer";
            case SHIPPER -> "shipper";
            case ADMIN -> "admin";
        };

        return accountTypeSegment
                + ":session:"
                + accountId;
    }
}
