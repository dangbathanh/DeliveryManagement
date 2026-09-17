package com.project.order_and_delivery_management.cod.internal.repository;

import com.project.order_and_delivery_management.cod.internal.entity.CodReturnReceivable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CodReturnReceivableRepository extends JpaRepository<CodReturnReceivable, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT obligation
            FROM CodReturnReceivable obligation
            WHERE obligation.orderId = :orderId
            """)
    Optional<CodReturnReceivable> findByOrderIdForUpdate(@Param("orderId") Long orderId);

    @Query("""
        SELECT
            obligation.id AS returnReceivableId,
            collection.id AS returnCollectionId,
            obligation.orderId AS orderId,
            obligation.assignmentId AS assignmentId,
            obligation.shipperId AS shipperId,
            receivable.ownerCustomerId AS senderCustomerId,
            obligation.advanceId AS advanceId,
            obligation.advanceRecoveryAmount AS advanceRecoveryAmount,
            obligation.outboundShippingFeeAmount AS outboundShippingFeeAmount,
            obligation.returnFeeAmount AS returnFeeAmount,
            obligation.totalAmount AS totalAmount,
            obligation.currency AS currency,
            obligation.startedAt AS startedAt,
            obligation.completedAt AS completedAt,
            collection.collectedAt AS collectedAt,
            receivable.status AS receivableStatus
        FROM CodReturnReceivable obligation
        JOIN CodReceivable receivable
            ON receivable.id = obligation.receivableId
        LEFT JOIN CodReturnCollection collection
            ON collection.returnReceivableId = obligation.id
        WHERE obligation.orderId = :orderId
          AND obligation.assignmentId = :assignmentId
          AND obligation.shipperId = :shipperId
        """)
    Optional<CodReturnProjection> findReturnSnapshot(
            @Param("orderId") Long orderId,
            @Param("assignmentId") Long assignmentId,
            @Param("shipperId") Long shipperId
    );

    @Query("""
    SELECT
        obligation.id AS returnReceivableId,
        collection.id AS returnCollectionId,
        obligation.orderId AS orderId,
        obligation.assignmentId AS assignmentId,
        obligation.shipperId AS shipperId,
        receivable.ownerCustomerId AS senderCustomerId,
        obligation.advanceId AS advanceId,
        obligation.advanceRecoveryAmount AS advanceRecoveryAmount,
        obligation.outboundShippingFeeAmount AS outboundShippingFeeAmount,
        obligation.returnFeeAmount AS returnFeeAmount,
        obligation.totalAmount AS totalAmount,
        obligation.currency AS currency,
        obligation.startedAt AS startedAt,
        obligation.completedAt AS completedAt,
        collection.collectedAt AS collectedAt,
        receivable.status AS receivableStatus
    FROM CodReturnReceivable obligation
    JOIN CodReceivable receivable
        ON receivable.id = obligation.receivableId
    LEFT JOIN CodReturnCollection collection
        ON collection.returnReceivableId = obligation.id
    WHERE obligation.assignmentId IN :assignmentIds
    """)
    List<CodReturnProjection> findReturnSnapshotsByAssignmentIdIn(
            @Param("assignmentIds") Collection<Long> assignmentIds
    );

}
