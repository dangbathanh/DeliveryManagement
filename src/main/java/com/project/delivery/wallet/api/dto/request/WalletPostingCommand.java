package com.project.delivery.wallet.api.dto.request;

import com.project.delivery.core.constant.WalletAccountType;
import com.project.delivery.core.constant.WalletReferenceType;

import java.time.Instant;

public record WalletPostingCommand(
        Long shipperId,
        WalletAccountType accountType,
        Long amount,
        String currency,
        String operationKey,
        WalletReferenceType referenceType,
        Long referenceId,
        Instant occurredAt
) {
}
