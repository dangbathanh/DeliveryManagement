package com.project.order_and_delivery_management.wallet.internal.service.shipperwallet;

import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWallet;
import com.project.order_and_delivery_management.wallet.internal.repository.ShipperWalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProvisioningTransactionalService {

    private final ShipperWalletRepository walletRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void provisionIfAbsent(Long shipperId) {
        if (walletRepository.existsByShipperId(shipperId)) {
            return;
        }

        walletRepository.saveAndFlush(
                ShipperWallet.create(shipperId)
        );
    }
}