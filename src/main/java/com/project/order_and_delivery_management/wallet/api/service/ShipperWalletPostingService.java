package com.project.order_and_delivery_management.wallet.api.service;

import com.project.order_and_delivery_management.wallet.api.dto.request.WalletPostingCommand;
import com.project.order_and_delivery_management.wallet.api.dto.response.WalletPostingResult;

public interface ShipperWalletPostingService {

    WalletPostingResult creditAvailable(
            WalletPostingCommand command
    );

    WalletPostingResult debitAvailable(
            WalletPostingCommand command
    );

    WalletPostingResult hold(
            WalletPostingCommand command
    );

    WalletPostingResult releaseHeld(
            WalletPostingCommand command
    );

    WalletPostingResult captureHeld(
            WalletPostingCommand command
    );
}