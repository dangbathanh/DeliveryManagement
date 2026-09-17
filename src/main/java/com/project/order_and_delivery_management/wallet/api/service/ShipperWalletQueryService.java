package com.project.order_and_delivery_management.wallet.api.service;

import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.wallet.api.dto.response.ShipperWalletBalanceResponse;
import com.project.order_and_delivery_management.wallet.api.dto.response.ShipperWalletEntryResponse;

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