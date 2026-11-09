package com.project.delivery.pricing.internal.repository;

import com.project.delivery.core.constant.ShippingRateCardStatus;
import com.project.delivery.pricing.internal.entity.ShippingRateCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ShippingRateCardRepository
        extends JpaRepository<ShippingRateCard, Long> {

    Page<ShippingRateCard> findByStatus(
            ShippingRateCardStatus status,
            Pageable pageable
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
}