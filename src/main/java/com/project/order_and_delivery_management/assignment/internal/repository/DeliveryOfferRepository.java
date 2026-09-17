package com.project.order_and_delivery_management.assignment.internal.repository;

import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryOffer;
import com.project.order_and_delivery_management.core.constant.DeliveryOfferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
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
public interface DeliveryOfferRepository
        extends JpaRepository<DeliveryOffer, Long> {

    Page<DeliveryOffer>
    findByShipperIdAndStatusAndExpiresAtAfter(
            Long shipperId,
            DeliveryOfferStatus status,
            Instant now,
            Pageable pageable
    );

    Optional<DeliveryOffer> findByIdAndShipperId(
            Long offerId,
            Long shipperId
    );

    Optional<DeliveryOffer> findByMatchingIdAndStatus(
            Long matchingId,
            DeliveryOfferStatus status
    );

    boolean existsByMatchingIdAndStatus(
            Long matchingId,
            DeliveryOfferStatus status
    );

    boolean existsByOrderIdAndStatus(
            Long orderId,
            DeliveryOfferStatus status
    );

    boolean existsByShipperIdAndStatus(
            Long shipperId,
            DeliveryOfferStatus status
    );

    boolean existsByMatchingIdAndShipperIdAndOfferedAtGreaterThanEqual(
            Long matchingId,
            Long shipperId,
            Instant searchStartedAt
    );

    @Query("""
            SELECT DISTINCT offer.shipperId
            FROM DeliveryOffer offer
            WHERE offer.shipperId IN :shipperIds
              AND offer.status = :status
            """)
    List<Long> findShipperIdsByStatus(
            @Param("shipperIds") Collection<Long> shipperIds,
            @Param("status") DeliveryOfferStatus status
    );

    @Query("""
            SELECT DISTINCT offer.shipperId
            FROM DeliveryOffer offer
            WHERE offer.matchingId = :matchingId
              AND offer.shipperId IN :shipperIds
              AND offer.offeredAt >= :searchStartedAt
            """)
    List<Long> findOfferedShipperIdsInWindow(
            @Param("matchingId") Long matchingId,
            @Param("shipperIds") Collection<Long> shipperIds,
            @Param("searchStartedAt") Instant searchStartedAt
    );

    @Query("""
            SELECT
                offer.id AS offerId,
                offer.orderId AS orderId,
                offer.matchingId AS matchingId,
                offer.shipperId AS shipperId
            FROM DeliveryOffer offer
            WHERE offer.id = :offerId
              AND offer.shipperId = :shipperId
            """)
    Optional<DeliveryOfferRoutingProjection>
    findRoutingByIdAndShipperId(
            @Param("offerId") Long offerId,
            @Param("shipperId") Long shipperId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT offer
            FROM DeliveryOffer offer
            WHERE offer.id = :offerId
              AND offer.shipperId = :shipperId
            """)
    Optional<DeliveryOffer> findByIdAndShipperIdForUpdate(
            @Param("offerId") Long offerId,
            @Param("shipperId") Long shipperId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT offer
            FROM DeliveryOffer offer
            WHERE offer.id = :offerId
            """)
    Optional<DeliveryOffer> findByIdForUpdate(
            @Param("offerId") Long offerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT offer
            FROM DeliveryOffer offer
            WHERE offer.matchingId = :matchingId
              AND offer.status = :status
            """)
    Optional<DeliveryOffer> findByMatchingIdAndStatusForUpdate(
            @Param("matchingId") Long matchingId,
            @Param("status") DeliveryOfferStatus status
    );
}