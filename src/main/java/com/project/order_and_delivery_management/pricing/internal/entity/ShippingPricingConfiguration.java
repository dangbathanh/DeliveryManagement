package com.project.order_and_delivery_management.pricing.internal.entity;

import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "shipping_pricing_configurations")
@Getter
@NoArgsConstructor
public class ShippingPricingConfiguration extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "active_rate_card_id", unique = true)
    ShippingRateCard activeRateCard;

    @Column(name = "next_version_number", nullable = false)
    long nextVersionNumber;

    @Version
    @Column(name = "lock_version", nullable = false)
    Long lockVersion;

    public long allocateVersionNumber() {
        long allocated = nextVersionNumber;
        nextVersionNumber = Math.incrementExact(nextVersionNumber);
        return allocated;
    }

    public void changeActiveRateCard(
            ShippingRateCard rateCard
    ) {
        activeRateCard = rateCard;
    }
}