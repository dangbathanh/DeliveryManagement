package com.project.order_and_delivery_management.wallet.internal.mapper;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.wallet.api.dto.response.ShipperWalletBalanceResponse;
import com.project.order_and_delivery_management.wallet.api.dto.response.ShipperWalletEntryResponse;
import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWallet;
import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWalletEntry;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ShipperWalletMapper {

    @Mapping(target = "entryId", source = "id")
    ShipperWalletEntryResponse toEntryResponse(
            ShipperWalletEntry entry
    );

    default ShipperWalletBalanceResponse toBalanceResponse(
            ShipperWallet wallet
    ) {
        long totalBalance = Math.addExact(
                wallet.getAvailableBalance(),
                wallet.getHeldBalance()
        );

        return new ShipperWalletBalanceResponse(
                wallet.getAvailableBalance(),
                wallet.getHeldBalance(),
                totalBalance,
                wallet.getCurrency()
        );
    }

    default ShipperWalletBalanceResponse zeroBalanceResponse() {
        return new ShipperWalletBalanceResponse(
                0L,
                0L,
                0L,
                BaseConstant.VND_CURRENCY
        );
    }
}