package com.project.order_and_delivery_management.voucher.internal.repository;

import com.project.order_and_delivery_management.voucher.internal.entity.VoucherRedemption;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VoucherRedemptionRepository
        extends JpaRepository<VoucherRedemption, Long> {

    long countByVoucherIdAndCustomerId(
            Long voucherId,
            Long customerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT redemption
    FROM VoucherRedemption redemption
    WHERE redemption.orderId = :orderId
    """)
    Optional<VoucherRedemption> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );

    @Query("""
    SELECT COUNT(redemption)
    FROM VoucherRedemption redemption
    WHERE redemption.voucherId = :voucherId
      AND redemption.customerId = :customerId
      AND redemption.releasedAt IS NULL
    """)
    long countActiveRedemptions(
            @Param("voucherId") Long voucherId,
            @Param("customerId") Long customerId
    );

    boolean existsByOrderId(Long orderId);
}