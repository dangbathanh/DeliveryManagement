package com.project.delivery.pricing.internal.service;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.pricing.api.dto.request.CreateShippingRateCardRequest;
import com.project.delivery.pricing.api.dto.request.DistanceTierRequest;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShippingRateCardValidatorTest {

    private final ShippingRateCardValidator validator = new ShippingRateCardValidator();

    @Test
    void isValid_acceptsAscendingTiersEndingWithoutLimit() {
        assertTrue(validator.isValid(request(tier(5_000L), tier(10_000L), tier(null))));
        assertTrue(validator.isValid(request(tier(null))));
    }

    @Test
    void isValid_rejectsBrokenTiers() {
        assertFalse(validator.isValid(request()));
        assertFalse(validator.isValid(request(tier(5_000L))));
        assertFalse(validator.isValid(request(tier(null), tier(null))));
        assertFalse(validator.isValid(request(tier(2_000L), tier(null))));
        assertFalse(validator.isValid(request(tier(10_000L), tier(5_000L), tier(null))));
        assertFalse(validator.isValid(request(tier(5_500L), tier(null))));
    }

    @Test
    void isValid_requiresEverySurcharge() {
        Map<GoodsType, Long> goods = goodsSurcharges();
        goods.remove(GoodsType.FOOD);
        assertFalse(validator.isValid(request(goods, weightSurcharges(), tier(null))));

        Map<GoodsWeightTier, Long> weights = weightSurcharges();
        weights.remove(GoodsWeightTier.UP_TO_2_KG);
        assertFalse(validator.isValid(request(goodsSurcharges(), weights, tier(null))));
    }

    private static CreateShippingRateCardRequest request(DistanceTierRequest... tiers) {
        return request(goodsSurcharges(), weightSurcharges(), tiers);
    }

    private static CreateShippingRateCardRequest request(
            Map<GoodsType, Long> goods,
            Map<GoodsWeightTier, Long> weights,
            DistanceTierRequest... tiers
    ) {
        return new CreateShippingRateCardRequest(
                DeliveryServiceType.MOTORBIKE, "Card", 2_000L, 15_000L, List.of(tiers), goods, weights);
    }

    private static DistanceTierRequest tier(Long toDistanceMeters) {
        return new DistanceTierRequest(toDistanceMeters, 5_000L);
    }

    private static Map<GoodsType, Long> goodsSurcharges() {
        Map<GoodsType, Long> surcharges = new EnumMap<>(GoodsType.class);
        for (GoodsType type : GoodsType.values()) {
            surcharges.put(type, 0L);
        }
        return surcharges;
    }

    private static Map<GoodsWeightTier, Long> weightSurcharges() {
        Map<GoodsWeightTier, Long> surcharges = new EnumMap<>(GoodsWeightTier.class);
        for (GoodsWeightTier tier : GoodsWeightTier.values()) {
            surcharges.put(tier, 0L);
        }
        return surcharges;
    }
}
