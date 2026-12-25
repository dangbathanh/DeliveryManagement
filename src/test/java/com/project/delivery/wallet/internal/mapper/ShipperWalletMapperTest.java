package com.project.delivery.wallet.internal.mapper;

import com.project.delivery.core.constant.WalletAccountType;
import com.project.delivery.core.constant.WalletEntryType;
import com.project.delivery.core.constant.WalletReferenceType;
import com.project.delivery.wallet.api.dto.response.ShipperWalletAccountBalanceResponse;
import com.project.delivery.wallet.api.dto.response.ShipperWalletBalanceResponse;
import com.project.delivery.wallet.api.dto.response.ShipperWalletEntryResponse;
import com.project.delivery.wallet.internal.entity.ShipperWallet;
import com.project.delivery.wallet.internal.entity.ShipperWalletEntry;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShipperWalletMapperTest {

    private static final Instant NOW = Instant.parse("2026-12-25T03:00:00Z");

    private final ShipperWalletMapper mapper = Mappers.getMapper(ShipperWalletMapper.class);

    @Test
    void toBalanceResponse_separatesAccounts() {
        ShipperWallet wallet = mock();
        when(wallet.getEarningsAvailableBalance()).thenReturn(100L);
        when(wallet.getEarningsHeldBalance()).thenReturn(20L);
        when(wallet.getOperatingAvailableBalance()).thenReturn(50L);
        when(wallet.getOperatingHeldBalance()).thenReturn(5L);

        assertEquals(
                new ShipperWalletBalanceResponse(
                        new ShipperWalletAccountBalanceResponse(100L, 20L, 120L),
                        new ShipperWalletAccountBalanceResponse(50L, 5L, 55L)
                ),
                mapper.toBalanceResponse(wallet)
        );
    }

    @Test
    void toEntryResponse_returnsDeltasAndAvailableBalance() {
        ShipperWalletEntry entry = ShipperWalletEntry.create(
                1L,
                WalletAccountType.OPERATING,
                WalletEntryType.HOLD,
                10L,
                "VND",
                40L,
                15L,
                "KEY",
                WalletReferenceType.ASSIGNMENT,
                2L,
                NOW
        );
        entry.setId(3L);

        assertEquals(
                new ShipperWalletEntryResponse(
                        3L,
                        WalletAccountType.OPERATING,
                        WalletEntryType.HOLD,
                        -10L,
                        10L,
                        40L,
                        WalletReferenceType.ASSIGNMENT,
                        2L,
                        NOW
                ),
                mapper.toEntryResponse(entry)
        );
    }
}
