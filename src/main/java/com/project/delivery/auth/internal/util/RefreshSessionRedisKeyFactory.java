package com.project.delivery.auth.internal.util;

import com.project.delivery.core.constant.AccountType;

import java.util.UUID;

public final class RefreshSessionRedisKeyFactory {

    private RefreshSessionRedisKeyFactory() {
    }

    public static String sessionPrefix(
            AccountType accountType,
            Long accountId
    ) {
        return accountTypeSegment(accountType)
                + ":session:"
                + requireAccountId(accountId)
                + ":";
    }

    public static String session(
            AccountType accountType,
            Long accountId,
            UUID sid
    ) {
        if (sid == null) {
            throw new IllegalArgumentException(
                    "Session ID must not be null"
            );
        }

        return sessionPrefix(accountType, accountId) + sid;
    }

    public static String sessionIndex(
            AccountType accountType,
            Long accountId
    ) {
        return accountTypeSegment(accountType)
                + ":sessions:"
                + requireAccountId(accountId);
    }

    private static String accountTypeSegment(AccountType accountType) {
        if (accountType == null) {
            throw new IllegalArgumentException(
                    "Account type must not be null"
            );
        }

        return switch (accountType) {
            case CUSTOMER -> "customer";
            case SHIPPER -> "shipper";
            case ADMIN -> "admin";
        };
    }

    private static Long requireAccountId(Long accountId) {
        if (accountId == null || accountId <= 0) {
            throw new IllegalArgumentException(
                    "Account ID must be positive"
            );
        }

        return accountId;
    }
}
