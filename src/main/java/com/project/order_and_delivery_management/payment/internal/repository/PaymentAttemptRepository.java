package com.project.order_and_delivery_management.payment.internal.repository;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentAttemptRepository
        extends JpaRepository<PaymentAttempt, Long> {

    Optional<PaymentAttempt>
    findByPaymentIdAndIdempotencyKey(
            Long paymentId,
            String idempotencyKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
SELECT attempt
FROM PaymentAttempt attempt
WHERE attempt.paymentId = :paymentId
  AND attempt.status IN :statuses
ORDER BY attempt.id ASC
""")
    List<PaymentAttempt> findByPaymentIdAndStatusesForUpdate(
            @Param("paymentId") Long paymentId,
            @Param("statuses")
            Collection<PaymentAttemptStatus> statuses
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT attempt
    FROM PaymentAttempt attempt
    WHERE attempt.id = :attemptId
    """)
    Optional<PaymentAttempt> findAttemptForUpdate(
            @Param("attemptId") Long attemptId
    );

    @Query("""
    SELECT
        payment.orderId AS orderId,
        payment.id AS paymentId,
        attempt.walletTopUpId AS walletTopUpId,
        attempt.id AS attemptId
    FROM PaymentAttempt attempt
    LEFT JOIN Payment payment
        ON payment.id = attempt.paymentId
    WHERE attempt.id = :attemptId
    """)
    Optional<PaymentAttemptRoutingProjection> findRoutingByAttemptId(
            @Param("attemptId") Long attemptId
    );

    @Query("""
    SELECT
    attempt.id AS attemptId,
    attempt.expiresAt AS expiresAt
    FROM PaymentAttempt attempt
    WHERE attempt.status IN :statuses
    AND attempt.expiresAt <= :cutoff
    AND (
      attempt.expiresAt > :cursorExpiresAt
      OR (
          attempt.expiresAt = :cursorExpiresAt
          AND attempt.id > :cursorAttemptId
      )
    )
    ORDER BY attempt.expiresAt ASC, attempt.id ASC
    """)
    List<PaymentReconciliationCandidateProjection>
    findDueReconciliationCandidatesAfter(
            @Param("statuses")
            Collection<PaymentAttemptStatus> statuses,
            @Param("cutoff") Instant cutoff,
            @Param("cursorExpiresAt") Instant cursorExpiresAt,
            @Param("cursorAttemptId") Long cursorAttemptId,
            Pageable pageable
    );

    Optional<PaymentAttempt>
    findFirstByPaymentIdOrderByIdDesc(Long paymentId);

    Optional<PaymentAttempt>
    findFirstByWalletTopUpIdOrderByIdDesc(Long walletTopUpId);


}