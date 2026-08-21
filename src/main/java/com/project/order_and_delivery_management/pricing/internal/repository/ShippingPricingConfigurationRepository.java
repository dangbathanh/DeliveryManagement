package com.project.order_and_delivery_management.pricing.internal.repository;

import com.project.order_and_delivery_management.pricing.internal.entity.ShippingPricingConfiguration;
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
        WHERE configuration.id = :configurationId
        """)
    Optional<ShippingPricingConfiguration> findByIdForUpdate(
            @Param("configurationId") Long configurationId
    );
}