package com.project.order_and_delivery_management.wallet.internal.repository;

import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWalletEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShipperWalletEntryRepository
        extends JpaRepository<ShipperWalletEntry, Long> {

    Optional<ShipperWalletEntry>
    findByWalletIdAndOperationKey(
            Long walletId,
            String operationKey
    );

    Page<ShipperWalletEntry>
    findByWalletIdOrderByOccurredAtDescIdDesc(
            Long walletId,
            Pageable pageable
    );
}