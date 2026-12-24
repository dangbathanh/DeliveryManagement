package com.project.delivery.wallet.internal.service.shipperwallet.impl;

import com.project.delivery.wallet.internal.entity.ShipperWallet;
import com.project.delivery.wallet.internal.repository.ShipperWalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProvisioningServiceImplTest {
    private static final long SHIPPER_ID = 30L;

    @Mock private ShipperWalletRepository wallets;
    @InjectMocks private ProvisioningServiceImpl service;

    @Test
    void provisionCreatesEmptyWallet() {
        service.provision(SHIPPER_ID);

        ArgumentCaptor<ShipperWallet> captor = ArgumentCaptor.forClass(ShipperWallet.class);
        verify(wallets).save(captor.capture());

        ShipperWallet wallet = captor.getValue();
        assertEquals(SHIPPER_ID, wallet.getShipperId());
        assertEquals(0L, wallet.getEarningsAvailableBalance());
        assertEquals(0L, wallet.getEarningsHeldBalance());
        assertEquals(0L, wallet.getOperatingAvailableBalance());
        assertEquals(0L, wallet.getOperatingHeldBalance());
    }
}
