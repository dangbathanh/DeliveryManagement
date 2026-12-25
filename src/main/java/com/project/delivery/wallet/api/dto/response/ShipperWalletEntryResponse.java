package com.project.delivery.wallet.api.dto.response;

import com.project.delivery.core.constant.WalletAccountType;
import com.project.delivery.core.constant.WalletEntryType;
import com.project.delivery.core.constant.WalletReferenceType;

import java.time.Instant;

public record ShipperWalletEntryResponse(
        Long entryId,
        WalletAccountType accountType,
        WalletEntryType type,
        long availableDelta,
        long heldDelta,
        long availableBalanceAfter,
        WalletReferenceType referenceType,
        Long referenceId,
        Instant occurredAt
) {
}
