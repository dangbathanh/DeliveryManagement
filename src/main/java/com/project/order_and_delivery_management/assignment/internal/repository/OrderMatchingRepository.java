package com.project.order_and_delivery_management.assignment.internal.repository;

import com.project.order_and_delivery_management.assignment.internal.entity.OrderMatching;
import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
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
public interface OrderMatchingRepository
        extends JpaRepository<OrderMatching, Long> {

    @Query("""
            SELECT
                matching.status AS status,
                COUNT(matching.id) AS total
            FROM OrderMatching matching
            GROUP BY matching.status
            """)
    List<OrderMatchingStatusCountProjection>
    countOperationalMatchingsByStatus();

    long countByStatusAndAssignedAtGreaterThanEqualAndAssignedAtLessThan(
            OrderMatchingStatus status,
            Instant from,
            Instant to
    );

    long countByStatusAndExhaustedAtGreaterThanEqualAndExhaustedAtLessThan(
            OrderMatchingStatus status,
            Instant from,
            Instant to
    );

    @Query(value = """
            SELECT AVG(
                TIMESTAMPDIFF(
                    MICROSECOND,
                    search_started_at,
                    assigned_at
                )
            ) / 1000000.0
            FROM order_matchings
            WHERE is_deleted = false
              AND status = 'ASSIGNED'
              AND assigned_at >= :from
              AND assigned_at < :to
            """, nativeQuery = true)
    Double averageSuccessfulMatchingSeconds(
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    Optional<OrderMatching> findByOrderId(Long orderId);

    @Query("""
            SELECT
                matching.id AS matchingId,
                matching.nextAttemptAt AS nextAttemptAt
            FROM OrderMatching matching
            WHERE matching.status = :status
              AND matching.nextAttemptAt IS NOT NULL
              AND matching.nextAttemptAt <= :cutoff
              AND (
                  matching.nextAttemptAt > :cursorNextAttemptAt
                  OR (
                      matching.nextAttemptAt = :cursorNextAttemptAt
                      AND matching.id > :cursorMatchingId
                  )
              )
            ORDER BY matching.nextAttemptAt ASC, matching.id ASC
            """)
    List<OrderMatchingDueCandidateProjection>
    findDueCandidatesAfter(
            @Param("status") OrderMatchingStatus status,
            @Param("cutoff") Instant cutoff,
            @Param("cursorNextAttemptAt") Instant cursorNextAttemptAt,
            @Param("cursorMatchingId") Long cursorMatchingId,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT matching
            FROM OrderMatching matching
            WHERE matching.id = :matchingId
            """)
    Optional<OrderMatching> findByIdForUpdate(
            @Param("matchingId") Long matchingId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT matching
            FROM OrderMatching matching
            WHERE matching.orderId = :orderId
            """)
    Optional<OrderMatching> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );

    List<OrderMatching> findByOrderIdIn(
            Collection<Long> orderIds
    );

}
