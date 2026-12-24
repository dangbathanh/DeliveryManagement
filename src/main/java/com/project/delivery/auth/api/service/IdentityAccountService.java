package com.project.delivery.auth.api.service;

import com.project.delivery.auth.api.model.CreateIdentityAccountCommand;
import com.project.delivery.core.constant.AccountType;

public interface IdentityAccountService {

    String createDisabledAccount(CreateIdentityAccountCommand command);

    void deleteAccount(AccountType accountType, String identityUserId);

    void synchronizeAccess(
            AccountType accountType,
            String identityUserId,
            Long accountId,
            boolean loginAllowed
    );
}
