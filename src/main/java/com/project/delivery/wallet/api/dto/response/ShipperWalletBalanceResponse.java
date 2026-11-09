package com.project.delivery.wallet.api.dto.response;

public record ShipperWalletBalanceResponse(
        ShipperWalletAccountBalanceResponse earnings,
        ShipperWalletAccountBalanceResponse operating,
        long totalBalance,
        String currency
) {
}
