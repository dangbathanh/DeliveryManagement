package com.project.order_and_delivery_management.payout.internal.repository;

import com.project.order_and_delivery_management.core.constant.RefundDisbursementStatus;
import com.project.order_and_delivery_management.payout.internal.entity.RefundDisbursement;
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
public interface RefundDisbursementRepository
        extends JpaRepository<RefundDisbursement, Long> {

    Optional<RefundDisbursement> findByRefundId(
            Long refundId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT disbursement
        FROM RefundDisbursement disbursement
        WHERE disbursement.refundId = :refundId
        """)
    Optional<RefundDisbursement> findByRefundIdForUpdate(
            @Param("refundId") Long refundId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT disbursement
        FROM RefundDisbursement disbursement
        WHERE disbursement.id = :disbursementId
        """)
    Optional<RefundDisbursement> findByIdForUpdate(
            @Param("disbursementId") Long disbursementId
    );

    @Query("""
    SELECT disbursement.id
    FROM RefundDisbursement disbursement
    WHERE disbursement.status = :status
    ORDER BY disbursement.id ASC
    """)
    List<Long> findSubmissionCandidateIds(
            @Param("status")
            RefundDisbursementStatus status,
            Pageable pageable
    );

    @Query("""
    SELECT disbursement.id
    FROM RefundDisbursement disbursement
    WHERE disbursement.status IN :statuses
      AND (
          disbursement.lastReconciledAt IS NULL
          OR disbursement.lastReconciledAt <= :cutoff
      )
    ORDER BY disbursement.id ASC
    """)
    List<Long> findReconciliationCandidateIds(
            @Param("statuses")
            Collection<RefundDisbursementStatus> statuses,
            @Param("cutoff") Instant cutoff,
            Pageable pageable
    );

}