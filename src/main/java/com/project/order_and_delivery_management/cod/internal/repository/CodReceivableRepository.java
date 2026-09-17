package com.project.order_and_delivery_management.cod.internal.repository;

import com.project.order_and_delivery_management.cod.internal.entity.CodReceivable;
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
public interface CodReceivableRepository
        extends JpaRepository<CodReceivable, Long> {

    Optional<CodReceivable> findByOrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT receivable
            FROM CodReceivable receivable
            WHERE receivable.orderId = :orderId
            """)
    Optional<CodReceivable> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );

    List<CodReceivable> findByOrderIdIn(Collection<Long> orderIds);

}