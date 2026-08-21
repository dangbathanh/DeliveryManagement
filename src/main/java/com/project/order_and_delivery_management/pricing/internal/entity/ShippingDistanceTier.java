package com.project.order_and_delivery_management.pricing.internal.entity;

import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Entity
@Table(name = "shipping_distance_tiers")
@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ShippingDistanceTier extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scope_rate_id", nullable = false)
    ShippingScopeRate scopeRate;

    @Column(name = "from_distance_meters", nullable = false)
    long fromDistanceMeters;

    @Column(name = "to_distance_meters")
    Long toDistanceMeters;

    @Column(name = "fee_per_started_kilometer", nullable = false)
    long feePerStartedKilometer;

    public static ShippingDistanceTier create(
            long fromDistanceMeters,
            Long toDistanceMeters,
            long feePerStartedKilometer
    ) {
        ShippingDistanceTier tier = new ShippingDistanceTier();
        tier.fromDistanceMeters = fromDistanceMeters;
        tier.toDistanceMeters = toDistanceMeters;
        tier.feePerStartedKilometer = feePerStartedKilometer;
        return tier;
    }

    void attachTo(ShippingScopeRate scopeRate) {
        this.scopeRate = scopeRate;
    }
}