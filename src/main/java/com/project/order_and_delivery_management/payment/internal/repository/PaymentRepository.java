package com.project.order_and_delivery_management.payment.internal.repository;

import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    Optional<Payment> findByOrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT payment
    FROM Payment payment
    WHERE payment.orderId = :orderId
    """)
    Optional<Payment> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT payment
    FROM Payment payment
    WHERE payment.id = :paymentId
    """)
    Optional<Payment> findPaymentForUpdate(
            @Param("paymentId") Long paymentId
    );
}