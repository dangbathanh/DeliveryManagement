package com.project.order_and_delivery_management.payout.internal.repository;

import com.project.order_and_delivery_management.core.constant.WithdrawalStatus;
import com.project.order_and_delivery_management.payout.internal.entity.Withdrawal;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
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
public interface WithdrawalRepository
        extends JpaRepository<Withdrawal, Long> {

    Optional<Withdrawal>
    findByShipperIdAndRequestIdempotencyKey(
            Long shipperId,
            String requestIdempotencyKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT withdrawal
        FROM Withdrawal withdrawal
        WHERE withdrawal.id = :withdrawalId
        """)
    Optional<Withdrawal> findByIdForUpdate(
            @Param("withdrawalId") Long withdrawalId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT withdrawal
        FROM Withdrawal withdrawal
        WHERE withdrawal.shipperId = :shipperId
          AND withdrawal.requestIdempotencyKey =
              :idempotencyKey
        """)
    Optional<Withdrawal>
    findByShipperIdAndRequestIdempotencyKeyForUpdate(
            @Param("shipperId") Long shipperId,
            @Param("idempotencyKey") String idempotencyKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT withdrawal
        FROM Withdrawal withdrawal
        WHERE withdrawal.shipperId = :shipperId
          AND withdrawal.openSlot = 1
        """)
    Optional<Withdrawal> findOpenByShipperIdForUpdate(
            @Param("shipperId") Long shipperId
    );

    @Query("""
        SELECT COUNT(withdrawal)
        FROM Withdrawal withdrawal
        WHERE withdrawal.shipperId = :shipperId
          AND withdrawal.createdAt >= :from
          AND withdrawal.createdAt < :to
        """)
    long countCreatedWithin(
            @Param("shipperId") Long shipperId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query("""
        SELECT COALESCE(SUM(withdrawal.amount), 0)
        FROM Withdrawal withdrawal
        WHERE withdrawal.shipperId = :shipperId
          AND withdrawal.createdAt >= :from
          AND withdrawal.createdAt < :to
        """)
    long sumAmountCreatedWithin(
            @Param("shipperId") Long shipperId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    Optional<Withdrawal> findByIdAndShipperId(
            Long id,
            Long shipperId
    );

    Page<Withdrawal> findByShipperIdOrderByCreatedAtDescIdDesc(
            Long shipperId,
            Pageable pageable
    );

    @Query("""
    SELECT withdrawal.id
    FROM Withdrawal withdrawal
    WHERE withdrawal.status IN :statuses
      AND (
            (
                withdrawal.lastReconciledAt IS NULL
                AND withdrawal.createdAt <= :cutoff
            )
            OR withdrawal.lastReconciledAt <= :cutoff
          )
    ORDER BY COALESCE(
        withdrawal.lastReconciledAt,
        withdrawal.createdAt
    ) ASC,
    withdrawal.id ASC
    """)
    List<Long> findDueReconciliationIds(
            @Param("statuses")
            Collection<WithdrawalStatus> statuses,
            @Param("cutoff")
            Instant cutoff,
            Pageable pageable
    );

}