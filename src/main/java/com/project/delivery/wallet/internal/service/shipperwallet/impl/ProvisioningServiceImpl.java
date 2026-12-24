package com.project.delivery.wallet.internal.service.shipperwallet.impl;

import com.project.delivery.wallet.api.service.ShipperWalletProvisioningService;
import com.project.delivery.wallet.internal.entity.ShipperWallet;
import com.project.delivery.wallet.internal.repository.ShipperWalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProvisioningServiceImpl
        implements ShipperWalletProvisioningService {

    private final ShipperWalletRepository walletRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void provision(Long shipperId) {
        walletRepository.save(ShipperWallet.create(shipperId));
    }
}
