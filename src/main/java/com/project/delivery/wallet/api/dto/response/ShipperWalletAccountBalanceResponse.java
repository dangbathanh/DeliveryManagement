package com.project.delivery.wallet.api.dto.response;

public record ShipperWalletAccountBalanceResponse(
        long availableBalance,
        long heldBalance,
        long totalBalance
) {
}
