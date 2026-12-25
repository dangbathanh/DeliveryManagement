package com.project.delivery.pricing.internal.mapper;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.pricing.api.dto.request.DistanceTierRequest;
import com.project.delivery.pricing.api.dto.request.ShippingRateCardConfigurationRequest;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.pricing.api.dto.response.ShippingRateCardDetailResponse;
import com.project.delivery.pricing.api.dto.response.ShippingRateCardSummaryResponse;
import com.project.delivery.pricing.internal.entity.ShippingDistanceTier;
import com.project.delivery.pricing.internal.entity.ShippingGoodsSurcharge;
import com.project.delivery.pricing.internal.entity.ShippingRateCard;
import com.project.delivery.pricing.internal.entity.ShippingWeightSurcharge;
import com.project.delivery.pricing.internal.repository.projection.ActiveRateCardView;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Mapper(componentModel = "spring")
public interface ShippingRateCardMapper {

    @Mapping(target = "rateCardId", source = "rateCard.id")
    @Mapping(target = "rateCardCode", source = "rateCard.code")
    @Mapping(target = "rateCardVersion", source = "rateCard.versionNumber")
    @Mapping(target = "returnFeeRatePercent", constant = "" + BaseConstant.RETURN_FEE_RATE_PERCENT)
    @Mapping(target = "returnFeePayer", constant = "SENDER")
    ShippingQuote toQuote(
            ActiveRateCardView rateCard,
            long distanceFee,
            long goodsSurcharge,
            long weightSurcharge,
            long grossShippingFee,
            long returnFeeAmount
    );

    default List<ShippingDistanceTier> toDistanceTiers(
            ShippingRateCardConfigurationRequest request
    ) {
        List<ShippingDistanceTier> tiers = new ArrayList<>();
        long fromDistanceMeters = request.baseDistanceMeters();

        for (DistanceTierRequest tier : request.distanceTiers()) {
            tiers.add(ShippingDistanceTier.create(
                    fromDistanceMeters,
                    tier.toDistanceMeters(),
                    tier.feePerStartedKilometer()
            ));

            if (tier.toDistanceMeters() != null) {
                fromDistanceMeters = tier.toDistanceMeters();
            }
        }

        return tiers;
    }

    default List<ShippingGoodsSurcharge> toGoodsSurcharges(
            ShippingRateCardConfigurationRequest request
    ) {
        return request.goodsSurcharges().entrySet().stream()
                .map(surcharge -> ShippingGoodsSurcharge.create(surcharge.getKey(), surcharge.getValue()))
                .toList();
    }

    default List<ShippingWeightSurcharge> toWeightSurcharges(
            ShippingRateCardConfigurationRequest request
    ) {
        return request.weightSurcharges().entrySet().stream()
                .map(surcharge -> ShippingWeightSurcharge.create(surcharge.getKey(), surcharge.getValue()))
                .toList();
    }

    default ShippingRateCardSummaryResponse toSummaryResponse(
            ShippingRateCard rateCard
    ) {
        if (rateCard == null) {
            return null;
        }

        return new ShippingRateCardSummaryResponse(
                rateCard.getId(),
                rateCard.getServiceType(),
                rateCard.getCode(),
                rateCard.getName(),
                rateCard.getVersionNumber(),
                rateCard.getStatus(),
                rateCard.getCurrency(),
                rateCard.getLockVersion(),
                rateCard.getActivatedAt(),
                rateCard.getRetiredAt(),
                rateCard.getCreatedAt()
        );
    }

    default List<ShippingRateCardSummaryResponse>
    toSummaryResponses(List<ShippingRateCard> rateCards) {
        if (rateCards == null || rateCards.isEmpty()) {
            return List.of();
        }

        return rateCards.stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    default ShippingRateCardDetailResponse toDetailResponse(
            ShippingRateCard rateCard
    ) {
        if (rateCard == null) {
            return null;
        }

        return new ShippingRateCardDetailResponse(
                rateCard.getId(),
                rateCard.getServiceType(),
                rateCard.getCode(),
                rateCard.getName(),
                rateCard.getVersionNumber(),
                rateCard.getStatus(),
                rateCard.getCurrency(),
                rateCard.getLockVersion(),
                rateCard.getActivatedAt(),
                rateCard.getRetiredAt(),
                rateCard.getCreatedAt(),
                rateCard.getBaseDistanceMeters(),
                rateCard.getBaseFee(),
                toDistanceTierResponses(rateCard.getDistanceTiers()),
                toGoodsSurchargeAmounts(rateCard.getGoodsSurcharges()),
                toWeightSurchargeAmounts(rateCard.getWeightSurcharges())
        );
    }

    default List<
            ShippingRateCardDetailResponse.DistanceTierResponse>
    toDistanceTierResponses(
            List<ShippingDistanceTier> distanceTiers
    ) {
        if (distanceTiers == null || distanceTiers.isEmpty()) {
            return List.of();
        }

        return distanceTiers.stream()
                .sorted(Comparator.comparingLong(
                        ShippingDistanceTier
                                ::getFromDistanceMeters
                ))
                .map(this::toDistanceTierResponse)
                .toList();
    }

    default ShippingRateCardDetailResponse.DistanceTierResponse
    toDistanceTierResponse(ShippingDistanceTier distanceTier) {
        return new ShippingRateCardDetailResponse
                .DistanceTierResponse(
                distanceTier.getToDistanceMeters(),
                distanceTier.getFeePerStartedKilometer()
        );
    }

    default Map<GoodsType, Long> toGoodsSurchargeAmounts(List<ShippingGoodsSurcharge> surcharges) {
        Map<GoodsType, Long> amounts = new EnumMap<>(GoodsType.class);
        surcharges.forEach(surcharge -> amounts.put(surcharge.getGoodsType(), surcharge.getAmount()));
        return amounts;
    }

    default Map<GoodsWeightTier, Long> toWeightSurchargeAmounts(List<ShippingWeightSurcharge> surcharges) {
        Map<GoodsWeightTier, Long> amounts = new EnumMap<>(GoodsWeightTier.class);
        surcharges.forEach(surcharge -> amounts.put(surcharge.getWeightTier(), surcharge.getAmount()));
        return amounts;
    }
}
