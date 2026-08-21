package com.project.order_and_delivery_management.core.constant;

public enum AuthDomain {

    CUSTOMER(
            "customer",
            "ACCOUNT_CUSTOMER"
    ),

    SHIPPER(
            "shipper",
            "ACCOUNT_SHIPPER"
    ),

    ADMIN(
            "admin",
            "ACCOUNT_ADMIN"
    );

    private final String redisPrefix;
    private final String accountAuthority;

    AuthDomain(
            String redisPrefix,
            String accountAuthority
    ) {
        this.redisPrefix = redisPrefix;
        this.accountAuthority = accountAuthority;
    }

    public String redisPrefix() {
        return redisPrefix;
    }

    public String accountAuthority() {
        return accountAuthority;
    }
}