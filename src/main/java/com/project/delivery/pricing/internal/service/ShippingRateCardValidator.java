package com.project.delivery.pricing.internal.service;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.pricing.api.dto.request.SaveShippingRateCardRequest;
import org.springframework.stereotype.Component;
import com.project.delivery.pricing.internal.entity.ShippingDistanceTier;
import com.project.delivery.pricing.internal.entity.ShippingGoodsSurcharge;
import com.project.delivery.pricing.internal.entity.ShippingRateCard;
import com.project.delivery.pricing.internal.entity.ShippingWeightSurcharge;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class ShippingRateCardValidator {

    public boolean isValid(
            SaveShippingRateCardRequest request
    ) {
        if (request == null
                || request.distanceTiers() == null
                || request.goodsSurcharges() == null
                || request.weightSurcharges() == null) {
            return false;
        }

        return hasAllGoodsTypes(request)
                && hasAllWeightTiers(request)
                && hasValidDistanceTiers(request);
    }

    private boolean hasAllGoodsTypes(
            SaveShippingRateCardRequest request
    ) {
        Set<GoodsType> actual = new HashSet<>();

        boolean unique = request.goodsSurcharges().stream()
                .map(
                        SaveShippingRateCardRequest
                                .GoodsSurchargeRequest::goodsType
                )
                .allMatch(actual::add);

        return unique
                && actual.equals(
                EnumSet.allOf(GoodsType.class)
        );
    }

    private boolean hasAllWeightTiers(
            SaveShippingRateCardRequest request
    ) {
        Set<GoodsWeightTier> actual = new HashSet<>();

        boolean unique = request.weightSurcharges().stream()
                .map(
                        SaveShippingRateCardRequest
                                .WeightSurchargeRequest::weightTier
                )
                .allMatch(actual::add);

        return unique
                && actual.equals(
                EnumSet.allOf(GoodsWeightTier.class)
        );
    }

    private boolean hasValidDistanceTiers(
            SaveShippingRateCardRequest request
    ) {
        if (request.baseDistanceMeters() == null
                || request.baseDistanceMeters() <= 0
                || isNotAlignedToBillingUnit(request.baseDistanceMeters())
                || request.distanceTiers().isEmpty()) {
            return false;
        }

        boolean containsInvalidTier = request.distanceTiers().stream()
                .anyMatch(tier ->
                        tier == null
                                || tier.fromDistanceMeters() == null
                                || tier.fromDistanceMeters() < 0
                                || isNotAlignedToBillingUnit(
                                tier.fromDistanceMeters()
                        )
                                || tier.feePerStartedKilometer() == null
                                || tier.feePerStartedKilometer() < 0
                                || tier.toDistanceMeters() != null
                                && isNotAlignedToBillingUnit(
                                tier.toDistanceMeters()
                        )
                );

        if (containsInvalidTier) {
            return false;
        }

        List<SaveShippingRateCardRequest.DistanceTierRequest> tiers =
                request.distanceTiers().stream()
                        .sorted(Comparator.comparingLong(
                                SaveShippingRateCardRequest
                                        .DistanceTierRequest
                                        ::fromDistanceMeters
                        ))
                        .toList();

        if (!tiers.getFirst()
                .fromDistanceMeters()
                .equals(request.baseDistanceMeters())) {
            return false;
        }

        for (int index = 0; index < tiers.size(); index++) {
            var current = tiers.get(index);
            boolean last = index == tiers.size() - 1;

            if (current.toDistanceMeters() == null) {
                return last;
            }

            if (current.toDistanceMeters()
                    <= current.fromDistanceMeters()) {
                return false;
            }

            if (last) {
                return false;
            }

            var next = tiers.get(index + 1);

            if (!current.toDistanceMeters().equals(
                    next.fromDistanceMeters()
            )) {
                return false;
            }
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