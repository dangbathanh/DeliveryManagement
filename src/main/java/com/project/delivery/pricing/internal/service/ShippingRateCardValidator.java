package com.project.delivery.pricing.internal.service;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.pricing.api.dto.request.DistanceTierRequest;
import com.project.delivery.pricing.api.dto.request.ShippingRateCardConfigurationRequest;
import org.springframework.stereotype.Component;
import com.project.delivery.pricing.internal.entity.ShippingDistanceTier;
import com.project.delivery.pricing.internal.entity.ShippingGoodsSurcharge;
import com.project.delivery.pricing.internal.entity.ShippingRateCard;
import com.project.delivery.pricing.internal.entity.ShippingWeightSurcharge;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ShippingRateCardValidator {

    public boolean isValid(ShippingRateCardConfigurationRequest request) {
        if (request == null
                || request.distanceTiers() == null
                || request.goodsSurcharges() == null
                || request.weightSurcharges() == null) {
            return false;
        }

        return hasAllSurcharges(request.goodsSurcharges(), GoodsType.class)
                && hasAllSurcharges(request.weightSurcharges(), GoodsWeightTier.class)
                && hasValidDistanceTiers(request);
    }

    private <E extends Enum<E>> boolean hasAllSurcharges(Map<E, Long> surcharges, Class<E> type) {
        return surcharges.keySet().equals(EnumSet.allOf(type))
                && surcharges.values().stream().allMatch(amount -> amount != null && amount >= 0);
    }

    private boolean hasValidDistanceTiers(ShippingRateCardConfigurationRequest request) {
        if (request.baseDistanceMeters() == null
                || request.baseDistanceMeters() <= 0
                || isNotAlignedToBillingUnit(request.baseDistanceMeters())) {
            return false;
        }

        List<DistanceTierRequest> tiers = request.distanceTiers();
        long previousDistanceMeters = request.baseDistanceMeters();

        for (int index = 0; index < tiers.size(); index++) {
            DistanceTierRequest tier = tiers.get(index);

            if (tier == null
                    || tier.feePerStartedKilometer() == null
                    || tier.feePerStartedKilometer() < 0) {
                return false;
            }

            Long toDistanceMeters = tier.toDistanceMeters();

            if (index == tiers.size() - 1) {
                return toDistanceMeters == null;
            }

            if (toDistanceMeters == null
                    || toDistanceMeters <= previousDistanceMeters
                    || isNotAlignedToBillingUnit(toDistanceMeters)) {
                return false;
            }

            previousDistanceMeters = toDistanceMeters;
        }

        return false;
    }

    private boolean isNotAlignedToBillingUnit(long distanceMeters) {
        return distanceMeters
                % BaseConstant.SHIPPING_BILLING_UNIT_METERS != 0;
    }

    public boolean isValidForActivation(ShippingRateCard rateCard) {
        if (rateCard == null
                || rateCard.getDistanceTiers() == null
                || rateCard.getGoodsSurcharges() == null
                || rateCard.getWeightSurcharges() == null) {
            return false;
        }

        boolean distanceTiersValid = hasValidDistanceTiers(rateCard);

        Set<GoodsType> actualGoodsTypes = new HashSet<>();

        boolean goodsSurchargesValid =
                rateCard.getGoodsSurcharges().stream()
                        .allMatch(surcharge ->
                                isValidGoodsSurcharge(
                                        surcharge,
                                        actualGoodsTypes
                                )
                        );

        Set<GoodsWeightTier> actualWeightTiers = new HashSet<>();

        boolean weightSurchargesValid =
                rateCard.getWeightSurcharges().stream()
                        .allMatch(surcharge ->
                                isValidWeightSurcharge(
                                        surcharge,
                                        actualWeightTiers
                                )
                        );

        return distanceTiersValid
                && goodsSurchargesValid
                && weightSurchargesValid
                && actualGoodsTypes.equals(EnumSet.allOf(GoodsType.class))
                && actualWeightTiers.equals(
                EnumSet.allOf(GoodsWeightTier.class)
        );
    }

    private boolean isValidGoodsSurcharge(
            ShippingGoodsSurcharge surcharge,
            Set<GoodsType> actualGoodsTypes
    ) {
        return surcharge != null
                && surcharge.getGoodsType() != null
                && surcharge.getAmount() >= 0
                && actualGoodsTypes.add(surcharge.getGoodsType());
    }

    private boolean isValidWeightSurcharge(
            ShippingWeightSurcharge surcharge,
            Set<GoodsWeightTier> actualWeightTiers
    ) {
        return surcharge != null
                && surcharge.getWeightTier() != null
                && surcharge.getAmount() >= 0
                && actualWeightTiers.add(surcharge.getWeightTier());
    }

    private boolean hasValidDistanceTiers(ShippingRateCard rateCard) {
        if (rateCard.getBaseDistanceMeters() <= 0
                || rateCard.getBaseDistanceMeters()
                > BaseConstant.SHIPPING_MAX_DISTANCE_METERS
                || isNotAlignedToBillingUnit(
                rateCard.getBaseDistanceMeters()
        )
                || rateCard.getBaseFee() < 0
                || rateCard.getDistanceTiers().isEmpty()) {
            return false;
        }

        List<ShippingDistanceTier> tiers =
                rateCard.getDistanceTiers().stream()
                        .sorted(Comparator.comparingLong(
                                ShippingDistanceTier::getFromDistanceMeters
                        ))
                        .toList();

        long expectedFrom = rateCard.getBaseDistanceMeters();

        for (int index = 0; index < tiers.size(); index++) {
            ShippingDistanceTier current = tiers.get(index);
            boolean last = index == tiers.size() - 1;

            if (current == null
                    || current.getFromDistanceMeters() != expectedFrom
                    || isNotAlignedToBillingUnit(
                    current.getFromDistanceMeters()
            )
                    || current.getFeePerStartedKilometer() < 0) {
                return false;
            }

            Long toDistanceMeters = current.getToDistanceMeters();

            if (toDistanceMeters == null) {
                return last;
            }

            if (last
                    || toDistanceMeters
                    <= current.getFromDistanceMeters()
                    || toDistanceMeters
                    > BaseConstant.SHIPPING_MAX_DISTANCE_METERS
                    || isNotAlignedToBillingUnit(toDistanceMeters)) {
                return false;
            }

            expectedFrom = toDistanceMeters;
        }

        return false;
    }

}