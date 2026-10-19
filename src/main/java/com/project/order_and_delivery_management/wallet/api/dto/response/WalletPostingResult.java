package com.project.order_and_delivery_management.wallet.api.dto.response;

import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletEntryType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;

import java.time.Instant;

public record WalletPostingResult(
        Long entryId,
        Long walletId,
        Long shipperId,
        WalletAccountType accountType,
        WalletEntryType type,
        Long amount,
        String currency,
        Long availableBalanceAfter,
        Long heldBalanceAfter,
        String operationKey,
        WalletReferenceType referenceType,
        Long referenceId,
        Instant occurredAt,
        boolean replayed
) {
}
