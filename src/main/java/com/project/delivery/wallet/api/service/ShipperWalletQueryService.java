package com.project.delivery.wallet.api.service;

import com.project.delivery.core.model.PagedData;
import com.project.delivery.wallet.api.dto.response.ShipperWalletBalanceResponse;
import com.project.delivery.wallet.api.dto.response.ShipperWalletEntryResponse;

public interface ShipperWalletQueryService {

    ShipperWalletBalanceResponse getBalance(
            Long shipperId
    );

    PagedData<ShipperWalletEntryResponse> getEntries(
            Long shipperId,
            int page,
            int size
    );
}