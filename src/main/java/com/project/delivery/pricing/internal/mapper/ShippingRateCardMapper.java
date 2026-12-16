package com.project.delivery.pricing.internal.mapper;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.pricing.api.dto.request.SaveShippingRateCardRequest;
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

import java.util.Comparator;
import java.util.List;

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
            SaveShippingRateCardRequest request
    ) {
        return request.distanceTiers().stream()
                .map(tier -> ShippingDistanceTier.create(
                        tier.fromDistanceMeters(),
                        tier.toDistanceMeters(),
                        tier.feePerStartedKilometer()
                ))
                .toList();
    }

    default List<ShippingGoodsSurcharge> toGoodsSurcharges(
            SaveShippingRateCardRequest request
    ) {
        return request.goodsSurcharges().stream()
                .map(surcharge ->
                        ShippingGoodsSurcharge.create(
                                surcharge.goodsType(),
                                surcharge.amount()
                        ))
                .toList();
    }

    default List<ShippingWeightSurcharge> toWeightSurcharges(
            SaveShippingRateCardRequest request
    ) {
        return request.weightSurcharges().stream()
                .map(surcharge ->
                        ShippingWeightSurcharge.create(
                                surcharge.weightTier(),
                                surcharge.amount()
                        ))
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
                toGoodsSurchargeResponses(
                        rateCard.getGoodsSurcharges()
                ),
                toWeightSurchargeResponses(
                        rateCard.getWeightSurcharges()
                )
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
                distanceTier.getFromDistanceMeters(),
                distanceTier.getToDistanceMeters(),
                distanceTier.getFeePerStartedKilometer()
        );
    }

    default List<
            ShippingRateCardDetailResponse.GoodsSurchargeResponse>
    toGoodsSurchargeResponses(
            List<ShippingGoodsSurcharge> surcharges
    ) {
        if (surcharges == null || surcharges.isEmpty()) {
            return List.of();
        }

        return surcharges.stream()
                .sorted(Comparator.comparingInt(
                        surcharge ->
                                surcharge.getGoodsType().ordinal()
                ))
                .map(this::toGoodsSurchargeResponse)
                .toList();
    }

    default ShippingRateCardDetailResponse.GoodsSurchargeResponse
    toGoodsSurchargeResponse(
            ShippingGoodsSurcharge surcharge
    ) {
        return new ShippingRateCardDetailResponse
                .GoodsSurchargeResponse(
                surcharge.getGoodsType(),
                surcharge.getAmount()
        );
    }

    default List<
            ShippingRateCardDetailResponse.WeightSurchargeResponse>
    toWeightSurchargeResponses(
            List<ShippingWeightSurcharge> surcharges
    ) {
        if (surcharges == null || surcharges.isEmpty()) {
            return List.of();
        }

        return surcharges.stream()
                .sorted(Comparator.comparingInt(
                        surcharge ->
                                surcharge.getWeightTier().ordinal()
                ))
                .map(this::toWeightSurchargeResponse)
                .toList();
    }

    default ShippingRateCardDetailResponse.WeightSurchargeResponse
    toWeightSurchargeResponse(
            ShippingWeightSurcharge surcharge
    ) {
        return new ShippingRateCardDetailResponse
                .WeightSurchargeResponse(
                surcharge.getWeightTier(),
                surcharge.getAmount()
        );
    }
}