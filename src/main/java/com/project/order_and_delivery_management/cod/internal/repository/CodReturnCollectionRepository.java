package com.project.order_and_delivery_management.cod.internal.repository;

import com.project.order_and_delivery_management.cod.internal.entity.CodReturnCollection;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CodReturnCollectionRepository extends JpaRepository<CodReturnCollection, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT collection
            FROM CodReturnCollection collection
            WHERE collection.orderId = :orderId
            """)
    Optional<CodReturnCollection> findByOrderIdForUpdate(@Param("orderId") Long orderId);
}
