package com.project.order_and_delivery_management.payout.internal.repository;

import com.project.order_and_delivery_management.payout.internal.entity.CustomerRefundAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRefundAccountRepository
        extends JpaRepository<CustomerRefundAccount, Long> {

    @Query("""
        SELECT account
        FROM CustomerRefundAccount account
        WHERE account.customerId = :customerId
          AND account.active = true
          AND account.isDeleted = false
        """)
    Optional<CustomerRefundAccount> findActiveByCustomerId(
            @Param("customerId") Long customerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT account
        FROM CustomerRefundAccount account
        WHERE account.customerId = :customerId
          AND account.isDeleted = false
        """)
    Optional<CustomerRefundAccount> findByCustomerIdForUpdate(
            @Param("customerId") Long customerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT account
        FROM CustomerRefundAccount account
        WHERE account.customerId = :customerId
          AND account.active = true
          AND account.isDeleted = false
        """)
    Optional<CustomerRefundAccount>
    findActiveByCustomerIdForUpdate(
            @Param("customerId") Long customerId
    );
}