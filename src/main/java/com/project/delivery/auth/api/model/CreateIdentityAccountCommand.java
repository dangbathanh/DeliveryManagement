package com.project.delivery.auth.api.model;

import com.project.delivery.core.constant.AccountType;

public record CreateIdentityAccountCommand(
        AccountType accountType,
        String username,
        String email,
        String password
) {

    @Override
    public String toString() {
        return "CreateIdentityAccountCommand[accountType=" + accountType + "]";
    }
}
