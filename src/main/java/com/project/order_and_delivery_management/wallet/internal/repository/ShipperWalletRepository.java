package com.project.order_and_delivery_management.wallet.internal.repository;

import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShipperWalletRepository
        extends JpaRepository<ShipperWallet, Long> {

    boolean existsByShipperId(Long shipperId);

    Optional<ShipperWallet> findByShipperId(Long shipperId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT wallet
            FROM ShipperWallet wallet
            WHERE wallet.shipperId = :shipperId
            """)
    Optional<ShipperWallet> findByShipperIdForUpdate(
            @Param("shipperId") Long shipperId
    );
}