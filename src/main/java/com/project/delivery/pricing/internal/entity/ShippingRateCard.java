package com.project.delivery.pricing.internal.entity;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.ShippingRateCardStatus;
import com.project.delivery.core.entity.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shipping_rate_cards")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ShippingRateCard extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    String code;

    @Column(nullable = false, length = 100)
    String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "service_type", nullable = false, updatable = false, length = 30)
    DeliveryServiceType serviceType;

    @Column(name = "version_number", nullable = false)
    long versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    ShippingRateCardStatus status;

    @Column(nullable = false, length = 3)
    String currency;

    @Column(name = "activated_at")
    Instant activatedAt;

    @Column(name = "retired_at")
    Instant retiredAt;

    @Version
    @Column(name = "lock_version", nullable = false)
    Long lockVersion;

    @Column(name = "base_distance_meters", nullable = false)
    long baseDistanceMeters;

    @Column(name = "base_fee", nullable = false)
    long baseFee;

    @OneToMany(
            mappedBy = "rateCard",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("fromDistanceMeters ASC")
    List<ShippingDistanceTier> distanceTiers = new ArrayList<>();

    @OneToMany(
            mappedBy = "rateCard",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("goodsType ASC")
    List<ShippingGoodsSurcharge> goodsSurcharges = new ArrayList<>();

    @OneToMany(
            mappedBy = "rateCard",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("weightTier ASC")
    List<ShippingWeightSurcharge> weightSurcharges = new ArrayList<>();

    public static ShippingRateCard createDraft(
            DeliveryServiceType serviceType,
            String code,
            String name,
            long versionNumber
    ) {
        ShippingRateCard rateCard = new ShippingRateCard();
        rateCard.serviceType = serviceType;
        rateCard.code = code;
        rateCard.name = name.trim();
        rateCard.versionNumber = versionNumber;
        rateCard.status = ShippingRateCardStatus.DRAFT;
        rateCard.currency = BaseConstant.VND_CURRENCY;
        return rateCard;
    }

    public boolean isNotDraft() {
        return status != ShippingRateCardStatus.DRAFT;
    }

    public void rename(String name) {
        if (isNotDraft()) {
            throw new IllegalStateException(
                    "Only draft rate card can be renamed"
            );
        }
        this.name = name.trim();
    }

    public void replaceConfiguration(
            long baseDistanceMeters,
            long baseFee,
            List<ShippingDistanceTier> distanceTiers,
            List<ShippingGoodsSurcharge> goodsSurcharges,
            List<ShippingWeightSurcharge> weightSurcharges
    ) {
        if (isNotDraft()) {
            throw new IllegalStateException(
                    "Only draft rate card can be updated"
            );
        }

        this.baseDistanceMeters = baseDistanceMeters;
        this.baseFee = baseFee;
        distanceTiers.forEach(this::addDistanceTier);
        goodsSurcharges.forEach(this::addGoodsSurcharge);
        weightSurcharges.forEach(this::addWeightSurcharge);
    }

    public void activate(Instant now) {
        if (isNotDraft()) {
            throw new IllegalStateException(
                    "Only draft rate card can be activated"
            );
        }

        status = ShippingRateCardStatus.ACTIVE;
        activatedAt = now;
        retiredAt = null;
    }

    public void retire(Instant now) {
        if (status != ShippingRateCardStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active rate card can be retired"
            );
        }

        status = ShippingRateCardStatus.RETIRED;
        retiredAt = now;
    }

    private void addDistanceTier(ShippingDistanceTier tier) {
        tier.attachTo(this);
        distanceTiers.add(tier);
    }

    private void addGoodsSurcharge(
            ShippingGoodsSurcharge surcharge
    ) {
        surcharge.attachTo(this);
        goodsSurcharges.add(surcharge);
    }

    private void addWeightSurcharge(
            ShippingWeightSurcharge surcharge
    ) {
        surcharge.attachTo(this);
        weightSurcharges.add(surcharge);
    }

    public void clearConfiguration() {
        if (isNotDraft()) {
            throw new IllegalStateException(
                    "Only draft rate card can be updated"
            );
        }

        distanceTiers.clear();
        goodsSurcharges.clear();
        weightSurcharges.clear();
    }

}