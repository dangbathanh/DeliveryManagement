package com.project.order_and_delivery_management.assignment.internal.repository;

import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryAssignmentRepository
        extends JpaRepository<DeliveryAssignment, Long>,
        JpaSpecificationExecutor<DeliveryAssignment> {

    @Query("""
            SELECT
                assignment.status AS status,
                COUNT(assignment.id) AS total
            FROM DeliveryAssignment assignment
            GROUP BY assignment.status
            """)
    List<DeliveryAssignmentStatusCountProjection>
    countOperationalAssignmentsByStatus();

    long countByAssignedAtGreaterThanEqualAndAssignedAtLessThan(
            Instant from,
            Instant to
    );

    long countByStatusAndEndedAtGreaterThanEqualAndEndedAtLessThan(
            DeliveryAssignmentStatus status,
            Instant from,
            Instant to
    );

    @Query("""
            SELECT COUNT(DISTINCT assignment.shipperId)
            FROM DeliveryAssignment assignment
            WHERE assignment.assignedAt >= :from
              AND assignment.assignedAt < :to
            """)
    long countDistinctAssignedShippers(
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query("""
            SELECT COUNT(DISTINCT assignment.shipperId)
            FROM DeliveryAssignment assignment
            WHERE assignment.status = :status
              AND assignment.endedAt >= :from
              AND assignment.endedAt < :to
            """)
    long countDistinctCompletedShippers(
            @Param("status") DeliveryAssignmentStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query(value = """
            SELECT AVG(
                TIMESTAMPDIFF(
                    MICROSECOND,
                    assigned_at,
                    picked_up_at
                )
            ) / 1000000.0
            FROM delivery_assignments
            WHERE is_deleted = false
              AND picked_up_at >= :from
              AND picked_up_at < :to
            """, nativeQuery = true)
    Double averagePickupWaitSeconds(
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query(value = """
            SELECT AVG(
                TIMESTAMPDIFF(
                    MICROSECOND,
                    delivery_started_at,
                    ended_at
                )
            ) / 1000000.0
            FROM delivery_assignments
            WHERE is_deleted = false
              AND status = 'COMPLETED'
              AND return_started_at IS NULL
              AND ended_at >= :from
              AND ended_at < :to
            """, nativeQuery = true)
    Double averageDeliverySeconds(
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query(value = """
            SELECT AVG(
                TIMESTAMPDIFF(
                    MICROSECOND,
                    return_started_at,
                    ended_at
                )
            ) / 1000000.0
            FROM delivery_assignments
            WHERE is_deleted = false
              AND status = 'COMPLETED'
              AND return_started_at IS NOT NULL
              AND ended_at >= :from
              AND ended_at < :to
            """, nativeQuery = true)
    Double averageReturnSeconds(
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    boolean existsByOrderIdAndStatus(
            Long orderId,
            DeliveryAssignmentStatus status
    );

    boolean existsByShipperIdAndStatus(
            Long shipperId,
            DeliveryAssignmentStatus status
    );

    boolean existsByOrderIdAndShipperIdAndStatusAndEndedAtGreaterThanEqual(
            Long orderId,
            Long shipperId,
            DeliveryAssignmentStatus status,
            Instant searchStartedAt
    );

    Optional<DeliveryAssignment> findByShipperIdAndStatus(
            Long shipperId,
            DeliveryAssignmentStatus status
    );

    Optional<DeliveryAssignment> findByOfferId(Long offerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT assignment
            FROM DeliveryAssignment assignment
            WHERE assignment.offerId = :offerId
            """)
    Optional<DeliveryAssignment> findByOfferIdForUpdate(
            @Param("offerId") Long offerId
    );

    @Query("""
            SELECT DISTINCT assignment.shipperId
            FROM DeliveryAssignment assignment
            WHERE assignment.shipperId IN :shipperIds
              AND assignment.status = :status
            """)
    List<Long> findShipperIdsByStatus(
            @Param("shipperIds") Collection<Long> shipperIds,
            @Param("status") DeliveryAssignmentStatus status
    );

    @Query("""
            SELECT DISTINCT assignment.shipperId
            FROM DeliveryAssignment assignment
            WHERE assignment.orderId = :orderId
              AND assignment.shipperId IN :shipperIds
              AND assignment.status = :status
              AND assignment.endedAt >= :searchStartedAt
            """)
    List<Long> findCancelledShipperIdsInWindow(
            @Param("orderId") Long orderId,
            @Param("shipperIds") Collection<Long> shipperIds,
            @Param("status") DeliveryAssignmentStatus status,
            @Param("searchStartedAt") Instant searchStartedAt
    );

    @Query("""
        SELECT
            assignment.id AS assignmentId,
            assignment.orderId AS orderId,
            assignment.shipperId AS shipperId
        FROM DeliveryAssignment assignment
        WHERE assignment.id = :assignmentId
          AND assignment.shipperId = :shipperId
        """)
    Optional<DeliveryAssignmentRoutingProjection>
    findRoutingByIdAndShipperId(
            @Param("assignmentId") Long assignmentId,
            @Param("shipperId") Long shipperId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT assignment
        FROM DeliveryAssignment assignment
        WHERE assignment.id = :assignmentId
          AND assignment.shipperId = :shipperId
        """)
    Optional<DeliveryAssignment>
    findByIdAndShipperIdForUpdate(
            @Param("assignmentId") Long assignmentId,
            @Param("shipperId") Long shipperId
    );

    List<DeliveryAssignment> findByOrderIdInAndStatusIn(
            Collection<Long> orderIds,
            Collection<DeliveryAssignmentStatus> statuses
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT assignment
        FROM DeliveryAssignment assignment
        WHERE assignment.id = :assignmentId
        """)
    Optional<DeliveryAssignment> findByIdForUpdate(
            @Param("assignmentId") Long assignmentId
    );

    Optional<DeliveryAssignment> findByOrderIdAndStatus(
            Long orderId,
            DeliveryAssignmentStatus status
    );

    Optional<DeliveryAssignment>
    findByIdAndShipperIdAndStatusIn(
            Long assignmentId,
            Long shipperId,
            Collection<DeliveryAssignmentStatus> statuses
    );

    Page<DeliveryAssignment> findByOrderId(
            Long orderId,
            Pageable pageable
    );

}
