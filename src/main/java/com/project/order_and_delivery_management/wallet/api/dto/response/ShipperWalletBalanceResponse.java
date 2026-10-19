package com.project.order_and_delivery_management.wallet.api.dto.response;

public record ShipperWalletBalanceResponse(
        ShipperWalletAccountBalanceResponse earnings,
        ShipperWalletAccountBalanceResponse operating,
        long totalBalance,
        String currency
) {
}
