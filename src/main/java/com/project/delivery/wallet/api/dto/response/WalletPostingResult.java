package com.project.delivery.wallet.api.dto.response;

import com.project.delivery.core.constant.WalletAccountType;
import com.project.delivery.core.constant.WalletEntryType;
import com.project.delivery.core.constant.WalletReferenceType;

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
