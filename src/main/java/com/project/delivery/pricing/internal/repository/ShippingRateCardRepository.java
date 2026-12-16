package com.project.delivery.pricing.internal.repository;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.ShippingRateCardStatus;
import com.project.delivery.pricing.internal.entity.ShippingRateCard;
import com.project.delivery.pricing.internal.repository.projection.DistanceTierView;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ShippingRateCardRepository
        extends JpaRepository<ShippingRateCard, Long> {

    Page<ShippingRateCard> findByStatus(
            ShippingRateCardStatus status,
            Pageable pageable
    );

    Page<ShippingRateCard> findByServiceType(
            DeliveryServiceType serviceType,
            Pageable pageable
    );

    Page<ShippingRateCard> findByServiceTypeAndStatus(
            DeliveryServiceType serviceType,
            ShippingRateCardStatus status,
            Pageable pageable
    );

    @Query("""
        SELECT rateCard.serviceType
        FROM ShippingRateCard rateCard
        WHERE rateCard.id = :rateCardId
        """)
    Optional<DeliveryServiceType> findServiceTypeById(
            @Param("rateCardId") Long rateCardId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT rateCard
        FROM ShippingRateCard rateCard
        WHERE rateCard.id = :rateCardId
        """)
    Optional<ShippingRateCard> findByIdForUpdate(
            @Param("rateCardId") Long rateCardId
    );

    @Query("""
        SELECT tier.fromDistanceMeters AS fromDistanceMeters,
               tier.toDistanceMeters AS toDistanceMeters,
               tier.feePerStartedKilometer AS feePerStartedKilometer
        FROM ShippingDistanceTier tier
        WHERE tier.rateCard.id = :rateCardId
        ORDER BY tier.fromDistanceMeters ASC
        """)
    List<DistanceTierView> findDistanceTiers(
            @Param("rateCardId") Long rateCardId
    );

    @Query("""
        SELECT surcharge.amount
        FROM ShippingGoodsSurcharge surcharge
        WHERE surcharge.rateCard.id = :rateCardId
          AND surcharge.goodsType = :goodsType
        """)
    Optional<Long> findGoodsSurchargeAmount(
            @Param("rateCardId") Long rateCardId,
            @Param("goodsType") GoodsType goodsType
    );

    @Query("""
        SELECT surcharge.amount
        FROM ShippingWeightSurcharge surcharge
        WHERE surcharge.rateCard.id = :rateCardId
          AND surcharge.weightTier = :weightTier
        """)
    Optional<Long> findWeightSurchargeAmount(
            @Param("rateCardId") Long rateCardId,
            @Param("weightTier") GoodsWeightTier weightTier
    );
}