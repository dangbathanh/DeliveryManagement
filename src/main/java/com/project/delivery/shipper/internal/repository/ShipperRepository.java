package com.project.delivery.shipper.internal.repository;

import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import jakarta.persistence.LockModeType;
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
public interface ShipperRepository extends JpaRepository<Shipper, Long>, JpaSpecificationExecutor<Shipper> {

    @Query("""
        SELECT
            shipper.onlineStatus AS onlineStatus,
            COUNT(shipper.id) AS total
        FROM Shipper shipper
        WHERE shipper.accessStatus = :accessStatus
          AND shipper.onboardingStatus = :onboardingStatus
        GROUP BY shipper.onlineStatus
        """)
    List<ShipperOnlineStatusCountProjection> countByOnlineStatus(
            @Param("accessStatus") ShipperAccessStatus accessStatus,
            @Param("onboardingStatus") ShipperOnboardingStatus onboardingStatus
    );

    Optional<Shipper> findByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByEmail(String email);

    boolean existsByKeycloakUserId(String keycloakUserId);

    boolean existsByLicensePlate(String licensePlate);

    boolean existsByDriverLicenseNumber(String driverLicenseNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select shipper from Shipper shipper where shipper.id = :id")
    Optional<Shipper> findByIdForUpdate(@Param("id") Long id);

    boolean existsByIdAndAccessStatusAndOnboardingStatusAndOnlineStatus(
            Long id,
            ShipperAccessStatus accessStatus,
            ShipperOnboardingStatus onboardingStatus,
            ShipperOnlineStatus onlineStatus
    );

    @Query("""
        select shipper.id
        from Shipper shipper
        where shipper.id in :shipperIds
          and shipper.accessStatus = :accessStatus
          and shipper.onboardingStatus = :onboardingStatus
          and shipper.onlineStatus = :onlineStatus
        """)
    List<Long> findIdsByStatuses(
            @Param("shipperIds") Collection<Long> shipperIds,
            @Param("accessStatus") ShipperAccessStatus accessStatus,
            @Param("onboardingStatus") ShipperOnboardingStatus onboardingStatus,
            @Param("onlineStatus") ShipperOnlineStatus onlineStatus
    );

    @Query("""
    SELECT
        shipper.id AS shipperId,
        shipper.fullName AS fullName,
        shipper.vehicleType AS vehicleType,
        shipper.licensePlate AS licensePlate,
        shipper.phoneNumber AS phoneNumber,
        shipper.ratingScoreTotal AS ratingScoreTotal,
        shipper.ratingCount AS ratingCount
    FROM Shipper shipper
    WHERE shipper.id IN :shipperIds
    """)
    List<ShipperPublicSummaryProjection> findPublicSummariesByIdIn(
            @Param("shipperIds") Collection<Long> shipperIds
    );

    @Query("""
        select shipper.id
        from Shipper shipper
        where shipper.keycloakSyncPending = true
          and shipper.id > :afterId
        order by shipper.id
        """)
    List<Long> findKeycloakSyncPendingIds(
            @Param("afterId") Long afterId,
            Pageable pageable
    );

    @Query("""
        select shipper.id
        from Shipper shipper
        where shipper.accessStatus = com.project.delivery.shipper.api.model.ShipperAccessStatus.SUSPENDED
          and shipper.suspendedUntil <= :now
          and shipper.id > :afterId
        order by shipper.id
        """)
    List<Long> findExpiredSuspensionIds(
            @Param("now") Instant now,
            @Param("afterId") Long afterId,
            Pageable pageable
    );
}
