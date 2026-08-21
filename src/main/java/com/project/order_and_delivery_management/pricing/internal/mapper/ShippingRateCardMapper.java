package com.project.order_and_delivery_management.pricing.internal.mapper;

import com.project.order_and_delivery_management.pricing.api.dto.request.SaveShippingRateCardRequest;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingRateCardDetailResponse;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingRateCardSummaryResponse;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingDistanceTier;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingGoodsSurcharge;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingRateCard;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingScopeRate;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingWeightSurcharge;
import org.mapstruct.Mapper;

import java.util.Comparator;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ShippingRateCardMapper {

    default List<ShippingScopeRate> toScopeRates(
            SaveShippingRateCardRequest request
    ) {
        return request.scopeRates().stream()
                .map(scope -> ShippingScopeRate.create(
                        scope.routeScope(),
                        scope.baseDistanceMeters(),
                        scope.baseFee(),
                        scope.distanceTiers().stream()
                                .map(tier ->
                                        ShippingDistanceTier.create(
                                                tier.fromDistanceMeters(),
                                                tier.toDistanceMeters(),
                                                tier.feePerStartedKilometer()
                                        ))
                                .toList()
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
                rateCard.getCode(),
                rateCard.getName(),
                rateCard.getVersionNumber(),
                rateCard.getStatus(),
                rateCard.getCurrency(),
                rateCard.getLockVersion(),
                rateCard.getActivatedAt(),
                rateCard.getRetiredAt(),
                rateCard.getCreatedAt(),
                toScopeRateResponses(rateCard.getScopeRates()),
                toGoodsSurchargeResponses(
                        rateCard.getGoodsSurcharges()
                ),
                toWeightSurchargeResponses(
                        rateCard.getWeightSurcharges()
                )
        );
    }

    default List<
            ShippingRateCardDetailResponse.ScopeRateResponse>
    toScopeRateResponses(
            List<ShippingScopeRate> scopeRates
    ) {
        if (scopeRates == null || scopeRates.isEmpty()) {
            return List.of();
        }

        return scopeRates.stream()
                .sorted(Comparator.comparingInt(
                        scopeRate ->
                                scopeRate.getRouteScope().ordinal()
                ))
                .map(this::toScopeRateResponse)
                .toList();
    }

    default ShippingRateCardDetailResponse.ScopeRateResponse
    toScopeRateResponse(ShippingScopeRate scopeRate) {
        return new ShippingRateCardDetailResponse.ScopeRateResponse(
                scopeRate.getRouteScope(),
                scopeRate.getBaseDistanceMeters(),
                scopeRate.getBaseFee(),
                toDistanceTierResponses(
                        scopeRate.getDistanceTiers()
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