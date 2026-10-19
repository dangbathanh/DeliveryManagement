package com.project.order_and_delivery_management.user.internal.repository;

import com.project.order_and_delivery_management.user.internal.entity.ShipperAvailabilitySession;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShipperAvailabilitySessionRepository
        extends JpaRepository<ShipperAvailabilitySession, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select session
        from ShipperAvailabilitySession session
        where session.shipperId = :shipperId
          and session.endedAt is null
        """)
    Optional<ShipperAvailabilitySession>
    findOpenByShipperIdForUpdate(
            @Param("shipperId") Long shipperId
    );

    Page<ShipperAvailabilitySession> findByShipperId(
            Long shipperId,
            Pageable pageable
    );

    @Query("""
        select coalesce(sum(session.durationMillis), 0)
        from ShipperAvailabilitySession session
        where session.shipperId = :shipperId
          and session.endedAt is not null
        """)
    Long sumCompletedDurationMillis(
            @Param("shipperId") Long shipperId
    );
}