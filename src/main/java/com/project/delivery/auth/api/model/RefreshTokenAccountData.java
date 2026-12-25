package com.project.delivery.auth.api.model;

import com.project.delivery.core.constant.AccountType;

public record RefreshTokenAccountData(
        AccountType accountType,
        Long accountId
) {
}
