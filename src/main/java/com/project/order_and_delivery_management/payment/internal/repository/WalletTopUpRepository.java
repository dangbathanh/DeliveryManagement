package com.project.order_and_delivery_management.payment.internal.repository;

import com.project.order_and_delivery_management.payment.internal.entity.WalletTopUp;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WalletTopUpRepository
        extends JpaRepository<WalletTopUp, Long> {

    Optional<WalletTopUp>
    findByShipperIdAndRequestIdempotencyKey(
            Long shipperId,
            String requestIdempotencyKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT topUp
        FROM WalletTopUp topUp
        WHERE topUp.id = :topUpId
        """)
    Optional<WalletTopUp> findByIdForUpdate(
            @Param("topUpId") Long topUpId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT topUp
        FROM WalletTopUp topUp
        WHERE topUp.shipperId = :shipperId
          AND topUp.requestIdempotencyKey = :idempotencyKey
        """)
    Optional<WalletTopUp>
    findByShipperIdAndRequestIdempotencyKeyForUpdate(
            @Param("shipperId") Long shipperId,
            @Param("idempotencyKey") String idempotencyKey
    );

    Optional<WalletTopUp> findByIdAndShipperId(
            Long id,
            Long shipperId
    );

}