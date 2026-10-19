package com.project.order_and_delivery_management.wallet.internal.mapper;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.wallet.api.dto.response.ShipperWalletBalanceResponse;
import com.project.order_and_delivery_management.wallet.api.dto.response.ShipperWalletAccountBalanceResponse;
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
        ShipperWalletAccountBalanceResponse earnings = accountBalance(
                wallet.getEarningsAvailableBalance(),
                wallet.getEarningsHeldBalance()
        );

        ShipperWalletAccountBalanceResponse operating = accountBalance(
                wallet.getOperatingAvailableBalance(),
                wallet.getOperatingHeldBalance()
        );

        return new ShipperWalletBalanceResponse(
                earnings,
                operating,
                Math.addExact(
                        earnings.totalBalance(),
                        operating.totalBalance()
                ),
                wallet.getCurrency()
        );
    }

    default ShipperWalletBalanceResponse zeroBalanceResponse() {
        return new ShipperWalletBalanceResponse(
                accountBalance(0L, 0L),
                accountBalance(0L, 0L),
                0L,
                BaseConstant.VND_CURRENCY
        );
    }

    private ShipperWalletAccountBalanceResponse accountBalance(
            long availableBalance,
            long heldBalance
    ) {
        return new ShipperWalletAccountBalanceResponse(
                availableBalance,
                heldBalance,
                Math.addExact(availableBalance, heldBalance)
        );
    }
}
