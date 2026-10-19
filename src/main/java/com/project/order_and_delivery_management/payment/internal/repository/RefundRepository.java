package com.project.order_and_delivery_management.payment.internal.repository;

import com.project.order_and_delivery_management.payment.internal.entity.Refund;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RefundRepository
        extends JpaRepository<Refund, Long> {

    Optional<Refund> findByPaymentId(Long paymentId);

    Optional<Refund> findByOrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT refund
        FROM Refund refund
        WHERE refund.paymentId = :paymentId
        """)
    Optional<Refund> findByPaymentIdForUpdate(
            @Param("paymentId") Long paymentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT refund
        FROM Refund refund
        WHERE refund.id = :refundId
        """)
    Optional<Refund> findByIdForUpdate(
            @Param("refundId") Long refundId
    );
}