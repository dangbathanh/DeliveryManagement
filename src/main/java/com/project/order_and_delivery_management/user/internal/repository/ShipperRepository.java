package com.project.order_and_delivery_management.user.internal.repository;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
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
public interface ShipperRepository extends JpaRepository<Shipper, Long> {

    @Query("""
        SELECT
            shipper.onlineStatus AS onlineStatus,
            COUNT(shipper.id) AS total
        FROM Shipper shipper
        WHERE shipper.accountStatus = :accountStatus
        GROUP BY shipper.onlineStatus
        """)
    List<ShipperOnlineStatusCountProjection> countByOnlineStatus(
            @Param("accountStatus") AccountStatus accountStatus
    );

    Optional<Shipper> findByPhoneNumber(String phoneNumber);

    Optional<Shipper> findByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByEmail(String email);

    boolean existsByLicensePlate(String licensePlate);

    boolean existsByDriverLicenseNumber(String driverLicenseNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select shipper from Shipper shipper where shipper.id = :id")
    Optional<Shipper> findByIdForUpdate(@Param("id") Long id);

    boolean existsByIdAndAccountStatusAndOnlineStatus(
            Long id,
            AccountStatus accountStatus,
            ShipperOnlineStatus onlineStatus
    );

    @Query("""
        select shipper.id
        from Shipper shipper
        where shipper.id in :shipperIds
          and shipper.accountStatus = :accountStatus
          and shipper.onlineStatus = :onlineStatus
        """)
    List<Long> findIdsByStatuses(
            @Param("shipperIds") Collection<Long> shipperIds,
            @Param("accountStatus") AccountStatus accountStatus,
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

}
