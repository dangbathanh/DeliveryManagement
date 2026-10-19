package com.project.order_and_delivery_management.payout.internal.repository;

import com.project.order_and_delivery_management.payout.internal.entity.PayoutAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PayoutAccountRepository
        extends JpaRepository<PayoutAccount, Long> {

    @Query("""
        SELECT account
        FROM PayoutAccount account
        WHERE account.shipperId = :shipperId
          AND account.active = true
          AND account.isDeleted = false
        """)
    Optional<PayoutAccount> findActiveByShipperId(
            @Param("shipperId") Long shipperId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT account
        FROM PayoutAccount account
        WHERE account.shipperId = :shipperId
          AND account.isDeleted = false
        """)
    Optional<PayoutAccount> findByShipperIdForUpdate(
            @Param("shipperId") Long shipperId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT account
        FROM PayoutAccount account
        WHERE account.shipperId = :shipperId
          AND account.active = true
          AND account.isDeleted = false
        """)
    Optional<PayoutAccount> findActiveByShipperIdForUpdate(
            @Param("shipperId") Long shipperId
    );
}