package com.project.order_and_delivery_management.pricing.internal.entity;

import com.project.order_and_delivery_management.core.constant.RouteScope;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shipping_scope_rates")
@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ShippingScopeRate extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rate_card_id", nullable = false)
    ShippingRateCard rateCard;

    @Enumerated(EnumType.STRING)
    @Column(name = "route_scope", nullable = false, length = 30)
    RouteScope routeScope;

    @Column(name = "base_distance_meters", nullable = false)
    long baseDistanceMeters;

    @Column(name = "base_fee", nullable = false)
    long baseFee;

    @OneToMany(
            mappedBy = "scopeRate",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("fromDistanceMeters ASC")
    List<ShippingDistanceTier> distanceTiers = new ArrayList<>();

    public static ShippingScopeRate create(
            RouteScope routeScope,
            long baseDistanceMeters,
            long baseFee,
            List<ShippingDistanceTier> tiers
    ) {
        ShippingScopeRate scopeRate = new ShippingScopeRate();
        scopeRate.routeScope = routeScope;
        scopeRate.baseDistanceMeters = baseDistanceMeters;
        scopeRate.baseFee = baseFee;

        tiers.forEach(scopeRate::addTier);
        return scopeRate;
    }

    void attachTo(ShippingRateCard rateCard) {
        this.rateCard = rateCard;
    }

    private void addTier(ShippingDistanceTier tier) {
        tier.attachTo(this);
        distanceTiers.add(tier);
    }
}