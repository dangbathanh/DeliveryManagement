package com.project.delivery.pricing.internal.entity;

import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "shipping_weight_surcharges")
@Getter
@NoArgsConstructor
public class ShippingWeightSurcharge extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rate_card_id", nullable = false)
    ShippingRateCard rateCard;

    @Enumerated(EnumType.STRING)
    @Column(name = "weight_tier", nullable = false, length = 50)
    GoodsWeightTier weightTier;

    @Column(nullable = false)
    long amount;

    public static ShippingWeightSurcharge create(
            GoodsWeightTier weightTier,
            long amount
    ) {
        ShippingWeightSurcharge surcharge =
                new ShippingWeightSurcharge();
        surcharge.weightTier = weightTier;
        surcharge.amount = amount;
        return surcharge;
    }

    void attachTo(ShippingRateCard rateCard) {
        this.rateCard = rateCard;
    }
}