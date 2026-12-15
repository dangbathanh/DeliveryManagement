package com.project.delivery.order.internal.repository;

import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.internal.entity.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository
        extends JpaRepository<Order, Long>,
        JpaSpecificationExecutor<Order> {

    @Query("""
            SELECT
                order.status AS status,
                COUNT(order.id) AS total
            FROM Order order
            GROUP BY order.status
            """)
    List<OrderStatusCountProjection> countOperationalOrdersByStatus();

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Instant from,
            Instant to
    );

    long countByDeliveredAtGreaterThanEqualAndDeliveredAtLessThan(
            Instant from,
            Instant to
    );

    long countByReturnedAtGreaterThanEqualAndReturnedAtLessThan(
            Instant from,
            Instant to
    );

    long countByCancelledAtGreaterThanEqualAndCancelledAtLessThan(
            Instant from,
            Instant to
    );

    Optional<Order> findByIdAndCustomerId(
            Long orderId,
            Long customerId
    );

    Optional<Order> findByCustomerIdAndIdempotencyKey(
            Long customerId,
            String idempotencyKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT order
    FROM Order order
    WHERE order.id = :orderId
      AND order.customerId = :customerId
    """)
    Optional<Order> findOwnedOrderForUpdate(
            @Param("orderId") Long orderId,
            @Param("customerId") Long customerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT order
    FROM Order order
    WHERE order.id = :orderId
      AND order.receiverCustomerId = :receiverCustomerId
    """)
    Optional<Order> findReceivedOrderForUpdate(
            @Param("orderId") Long orderId,
            @Param("receiverCustomerId") Long receiverCustomerId
    );

    Optional<Order> findByIdAndReceiverCustomerId(
            Long orderId,
            Long receiverCustomerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT order
    FROM Order order
    WHERE order.id = :orderId
    """)
    Optional<Order> findOrderForUpdate(
            @Param("orderId") Long orderId
    );


    @Query("""
SELECT
order.id AS orderId,
order.paymentDueAt AS paymentDueAt
FROM Order order
WHERE order.status = :status
  AND order.paymentDueAt IS NOT NULL
  AND order.paymentDueAt <= :cutoff
  AND (
    order.paymentDueAt > :cursorPaymentDueAt
    OR (
        order.paymentDueAt = :cursorPaymentDueAt
        AND order.id > :cursorOrderId
    )
  )
ORDER BY order.paymentDueAt ASC, order.id ASC
""")
    List<OnlinePaymentExpiryCandidateProjection>
    findDueOnlinePaymentExpiryCandidatesAfter(
            @Param("status") OrderStatus status,
            @Param("cutoff") Instant cutoff,
            @Param("cursorPaymentDueAt")
            Instant cursorPaymentDueAt,
            @Param("cursorOrderId") Long cursorOrderId,
            Pageable pageable
    );

}
