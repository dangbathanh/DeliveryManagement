package com.project.order_and_delivery_management.wallet.api.dto.response;

import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletEntryType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;

import java.time.Instant;

public record ShipperWalletEntryResponse(
        Long entryId,
        WalletAccountType accountType,
        WalletEntryType type,
        long amount,
        String currency,
        long availableDelta,
        long heldDelta,
        long availableBalanceAfter,
        long heldBalanceAfter,
        WalletReferenceType referenceType,
        Long referenceId,
        Instant occurredAt
) {
}
