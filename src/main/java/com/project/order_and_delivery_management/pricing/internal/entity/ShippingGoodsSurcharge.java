package com.project.order_and_delivery_management.pricing.internal.entity;

import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "shipping_goods_surcharges")
@Getter
@NoArgsConstructor
public class ShippingGoodsSurcharge extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rate_card_id", nullable = false)
    ShippingRateCard rateCard;

    @Enumerated(EnumType.STRING)
    @Column(name = "goods_type", nullable = false, length = 50)
    GoodsType goodsType;

    @Column(nullable = false)
    long amount;

    public static ShippingGoodsSurcharge create(
            GoodsType goodsType,
            long amount
    ) {
        ShippingGoodsSurcharge surcharge =
                new ShippingGoodsSurcharge();
        surcharge.goodsType = goodsType;
        surcharge.amount = amount;
        return surcharge;
    }

    void attachTo(ShippingRateCard rateCard) {
        this.rateCard = rateCard;
    }
}