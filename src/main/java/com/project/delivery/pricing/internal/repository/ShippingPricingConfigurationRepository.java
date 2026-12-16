package com.project.delivery.pricing.internal.repository;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.pricing.internal.entity.ShippingPricingConfiguration;
import com.project.delivery.pricing.internal.repository.projection.ActiveRateCardView;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ShippingPricingConfigurationRepository
        extends JpaRepository<ShippingPricingConfiguration, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT configuration
        FROM ShippingPricingConfiguration configuration
        WHERE configuration.serviceType = :serviceType
        """)
    Optional<ShippingPricingConfiguration> findByServiceTypeForUpdate(
            @Param("serviceType") DeliveryServiceType serviceType
    );

    @Query("""
        SELECT rateCard.id AS id,
               rateCard.code AS code,
               rateCard.versionNumber AS versionNumber,
               rateCard.status AS status,
               rateCard.currency AS currency,
               rateCard.baseDistanceMeters AS baseDistanceMeters,
               rateCard.baseFee AS baseFee
        FROM ShippingPricingConfiguration configuration
        JOIN configuration.activeRateCard rateCard
        WHERE configuration.serviceType = :serviceType
        """)
    Optional<ActiveRateCardView> findActiveRateCard(
            @Param("serviceType") DeliveryServiceType serviceType
    );
}