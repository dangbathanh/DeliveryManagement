package com.project.order_and_delivery_management.cod.internal.repository;

import com.project.order_and_delivery_management.cod.internal.entity.CodCollection;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface CodCollectionRepository extends JpaRepository<CodCollection, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT collection
            FROM CodCollection collection
            WHERE collection.orderId = :orderId
            ORDER BY collection.payer
            """)
    List<CodCollection> findByOrderIdForUpdate(@Param("orderId") Long orderId);

    List<CodCollection> findByAssignmentIdIn(
            Collection<Long> assignmentIds
    );

}