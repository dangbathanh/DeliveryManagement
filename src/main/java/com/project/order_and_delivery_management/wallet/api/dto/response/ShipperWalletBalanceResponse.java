package com.project.order_and_delivery_management.wallet.api.dto.response;

public record ShipperWalletBalanceResponse(
        long availableBalance,
        long heldBalance,
        long totalBalance,
        String currency
) {
}