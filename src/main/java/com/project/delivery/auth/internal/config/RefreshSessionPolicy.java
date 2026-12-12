package com.project.delivery.auth.internal.config;

import com.project.delivery.core.constant.AccountType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;

@Component
public class RefreshSessionPolicy {

    private final Duration customerAbsoluteTimeout;
    private final Duration shipperAbsoluteTimeout;
    private final Duration adminAbsoluteTimeout;
    private final int customerMaxSessions;
    private final int shipperMaxSessions;
    private final int adminMaxSessions;

    public RefreshSessionPolicy(
            @Value("${app.auth.session.absolute-timeout.customer:0s}") Duration customerAbsoluteTimeout,
            @Value("${app.auth.session.absolute-timeout.shipper:0s}") Duration shipperAbsoluteTimeout,
            @Value("${app.auth.session.absolute-timeout.admin:0s}") Duration adminAbsoluteTimeout,
            @Value("${app.auth.session.max-sessions.customer:3}") int customerMaxSessions,
            @Value("${app.auth.session.max-sessions.shipper:1}") int shipperMaxSessions,
            @Value("${app.auth.session.max-sessions.admin:1}") int adminMaxSessions
    ) {
        this.customerAbsoluteTimeout = requireNotNegative(customerAbsoluteTimeout, "customer");
        this.shipperAbsoluteTimeout = requireNotNegative(shipperAbsoluteTimeout, "shipper");
        this.adminAbsoluteTimeout = requireNotNegative(adminAbsoluteTimeout, "admin");
        this.customerMaxSessions = requirePositive(customerMaxSessions, "customer");
        this.shipperMaxSessions = requirePositive(shipperMaxSessions, "shipper");
        this.adminMaxSessions = requirePositive(adminMaxSessions, "admin");
    }

    public static RefreshSessionPolicy defaults() {
        return new RefreshSessionPolicy(Duration.ZERO, Duration.ZERO, Duration.ZERO, 3, 1, 1);
    }

    public Duration absoluteTimeout(AccountType accountType) {
        return switch (accountType) {
            case CUSTOMER -> customerAbsoluteTimeout;
            case SHIPPER -> shipperAbsoluteTimeout;
            case ADMIN -> adminAbsoluteTimeout;
        };
    }

    public int maxSessions(AccountType accountType) {
        return switch (accountType) {
            case CUSTOMER -> customerMaxSessions;
            case SHIPPER -> shipperMaxSessions;
            case ADMIN -> adminMaxSessions;
        };
    }

    private static Duration requireNotNegative(Duration value, String accountType) {
        Objects.requireNonNull(value, "absolute-timeout." + accountType);

        if (value.isNegative()) {
            throw new IllegalArgumentException(
                    "app.auth.session.absolute-timeout." + accountType + " must not be negative"
            );
        }

        return value;
    }

    private static int requirePositive(int value, String accountType) {
        if (value < 1) {
            throw new IllegalArgumentException(
                    "app.auth.session.max-sessions." + accountType + " must be at least 1"
            );
        }

        return value;
    }
}
