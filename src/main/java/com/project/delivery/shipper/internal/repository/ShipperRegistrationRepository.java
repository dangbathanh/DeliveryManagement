package com.project.delivery.shipper.internal.repository;

import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.shipper.internal.entity.ShipperRegistration;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShipperRegistrationRepository
        extends JpaRepository<ShipperRegistration, Long> {

    boolean existsByShipper_IdAndStatus(
            Long shipperId,
            ShipperRegistrationStatus status
    );

    Optional<ShipperRegistration>
    findFirstByShipper_IdOrderByCreatedAtDesc(Long shipperId);


    @EntityGraph(attributePaths = "shipper")
    Page<ShipperRegistration> findByStatus(
            ShipperRegistrationStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "shipper")
    @Query("""
        SELECT registration
        FROM ShipperRegistration registration
        WHERE registration.id = :registrationId
        """)
    Optional<ShipperRegistration> findDetailById(
            @Param("registrationId") Long registrationId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT registration
        FROM ShipperRegistration registration
        JOIN FETCH registration.shipper
        WHERE registration.id = :registrationId
        """)
    Optional<ShipperRegistration> findForReviewById(
            @Param("registrationId") Long registrationId
    );

}