package com.project.order_and_delivery_management.wallet.api.dto.response;

public record ShipperWalletAccountBalanceResponse(
        long availableBalance,
        long heldBalance,
        long totalBalance
) {
}
