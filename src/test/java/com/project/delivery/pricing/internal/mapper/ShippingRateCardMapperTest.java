package com.project.delivery.pricing.internal.mapper;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.pricing.api.dto.request.CreateShippingRateCardRequest;
import com.project.delivery.pricing.api.dto.request.DistanceTierRequest;
import com.project.delivery.pricing.api.dto.response.ShippingRateCardDetailResponse;
import com.project.delivery.pricing.api.dto.response.ShippingRateCardDetailResponse.DistanceTierResponse;
import com.project.delivery.pricing.internal.entity.ShippingDistanceTier;
import com.project.delivery.pricing.internal.entity.ShippingRateCard;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShippingRateCardMapperTest {

    private static final String REQUEST = """
            {
              "serviceType": "MOTORBIKE",
              "name": "Card",
              "baseDistanceMeters": 2000,
              "baseFee": 15000,
              "distanceTiers": [
                { "toDistanceMeters": 10000, "feePerStartedKilometer": 5000 },
                { "toDistanceMeters": null, "feePerStartedKilometer": 4000 }
              ],
              "goodsSurcharges": { "FOOD": 3000, "STANDARD": 0 },
              "weightSurcharges": { "UP_TO_2_KG": 0 }
            }
            """;

    private final ShippingRateCardMapper mapper = Mappers.getMapper(ShippingRateCardMapper.class);
    private final CreateShippingRateCardRequest request =
            JsonMapper.builder().build().readValue(REQUEST, CreateShippingRateCardRequest.class);

    @Test
    void toDistanceTiers_startsEachTierWherePreviousEnds() {
        List<ShippingDistanceTier> tiers = mapper.toDistanceTiers(request);

        assertEquals(List.of(2_000L, 10_000L),
                tiers.stream().map(ShippingDistanceTier::getFromDistanceMeters).toList());
        assertEquals(10_000L, tiers.getFirst().getToDistanceMeters());
        assertEquals(4_000L, tiers.getLast().getFeePerStartedKilometer());
    }

    @Test
    void toDetailResponse_returnsSameShapeAsRequest() {
        ShippingRateCard rateCard =
                ShippingRateCard.createDraft(DeliveryServiceType.MOTORBIKE, "CODE-1", "Card", 1L);
        rateCard.replaceConfiguration(
                request.baseDistanceMeters(),
                request.baseFee(),
                mapper.toDistanceTiers(request),
                mapper.toGoodsSurcharges(request),
                mapper.toWeightSurcharges(request)
        );

        ShippingRateCardDetailResponse response = mapper.toDetailResponse(rateCard);

        assertEquals(
                List.of(new DistanceTierResponse(10_000L, 5_000L), new DistanceTierResponse(null, 4_000L)),
                response.distanceTiers());
        assertEquals(Map.of(GoodsType.STANDARD, 0L, GoodsType.FOOD, 3_000L), response.goodsSurcharges());
        assertEquals(Map.of(GoodsWeightTier.UP_TO_2_KG, 0L), response.weightSurcharges());
    }

    @Test
    void request_validatesTiersAndSurchargeAmounts() {
        CreateShippingRateCardRequest invalid = new CreateShippingRateCardRequest(
                DeliveryServiceType.MOTORBIKE,
                "Card",
                2_000L,
                15_000L,
                List.of(new DistanceTierRequest(null, -1L)),
                Map.of(GoodsType.FOOD, -1L),
                Map.of(GoodsWeightTier.UP_TO_2_KG, -1L)
        );

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertEquals(0, factory.getValidator().validate(request).size());
            assertEquals(3, factory.getValidator().validate(invalid).size());
        }
    }
}
