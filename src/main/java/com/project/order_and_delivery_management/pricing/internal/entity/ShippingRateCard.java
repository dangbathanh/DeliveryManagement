package com.project.order_and_delivery_management.pricing.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ShippingRateCardStatus;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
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

    @Column(name = "version_number", nullable = false, unique = true)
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

    @OneToMany(
            mappedBy = "rateCard",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("routeScope ASC")
    List<ShippingScopeRate> scopeRates = new ArrayList<>();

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
            String code,
            String name,
            long versionNumber
    ) {
        ShippingRateCard rateCard = new ShippingRateCard();
        rateCard.code = code;
        rateCard.name = name.trim();
        rateCard.versionNumber = versionNumber;
        rateCard.status = ShippingRateCardStatus.DRAFT;
        rateCard.currency = BaseConstant.VND_CURRENCY;
        return rateCard;
    }

    public boolean isDraft() {
        return status == ShippingRateCardStatus.DRAFT;
    }

    public void rename(String name) {
        if (!isDraft()) {
            throw new IllegalStateException(
                    "Only draft rate card can be renamed"
            );
        }
        this.name = name.trim();
    }

    public void replaceConfiguration(
            List<ShippingScopeRate> scopeRates,
            List<ShippingGoodsSurcharge> goodsSurcharges,
            List<ShippingWeightSurcharge> weightSurcharges
    ) {
        if (!isDraft()) {
            throw new IllegalStateException(
                    "Only draft rate card can be updated"
            );
        }

        scopeRates.forEach(this::addScopeRate);
        goodsSurcharges.forEach(this::addGoodsSurcharge);
        weightSurcharges.forEach(this::addWeightSurcharge);
    }

    public void activate(Instant now) {
        if (!isDraft()) {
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

    private void addScopeRate(ShippingScopeRate scopeRate) {
        scopeRate.attachTo(this);
        scopeRates.add(scopeRate);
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
        if (!isDraft()) {
            throw new IllegalStateException(
                    "Only draft rate card can be updated"
            );
        }

        scopeRates.clear();
        goodsSurcharges.clear();
        weightSurcharges.clear();
    }

}