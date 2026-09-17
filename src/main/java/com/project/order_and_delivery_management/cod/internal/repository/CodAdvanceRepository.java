package com.project.order_and_delivery_management.cod.internal.repository;

import com.project.order_and_delivery_management.cod.internal.entity.CodAdvance;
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
public interface CodAdvanceRepository
        extends JpaRepository<CodAdvance, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT advance
            FROM CodAdvance advance
            WHERE advance.orderId = :orderId
            """)
    Optional<CodAdvance> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );

    List<CodAdvance> findByAssignmentIdIn(Collection<Long> assignmentIds);

}