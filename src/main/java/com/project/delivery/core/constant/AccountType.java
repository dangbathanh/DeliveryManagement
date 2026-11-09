package com.project.delivery.core.constant;

public enum AccountType {

    CUSTOMER("ACCOUNT_CUSTOMER"),

    SHIPPER("ACCOUNT_SHIPPER"),

    ADMIN("ACCOUNT_ADMIN");

    private final String accountAuthority;

    AccountType(String accountAuthority) {
        this.accountAuthority = accountAuthority;
    }

    public String accountAuthority() {
        return accountAuthority;
    }
}
