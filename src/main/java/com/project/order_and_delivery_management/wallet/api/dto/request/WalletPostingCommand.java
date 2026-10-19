package com.project.order_and_delivery_management.wallet.api.dto.request;

import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;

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
