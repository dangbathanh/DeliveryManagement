package com.project.order_and_delivery_management.pricing.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ShippingFeePayer;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.ShippingRateCardStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.pricing.api.dto.request.ShippingPricingRequest;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingQuote;
import com.project.order_and_delivery_management.pricing.api.service.ShippingPricingService;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingDistanceTier;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingGoodsSurcharge;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingPricingConfiguration;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingRateCard;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingScopeRate;
import com.project.order_and_delivery_management.pricing.internal.entity.ShippingWeightSurcharge;
import com.project.order_and_delivery_management.pricing.internal.repository.ShippingPricingConfigurationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShippingPricingServiceImpl implements ShippingPricingService {

    private final ShippingPricingConfigurationRepository configurationRepository;

    @Override
    @Transactional(readOnly = true)
    public ShippingQuote calculate(ShippingPricingRequest request) {
        validateRequest(request);

        ShippingPricingConfiguration configuration =
                configurationRepository.findById(
                                BaseConstant.SHIPPING_PRICING_CONFIGURATION_ID
                        )
                        .orElseThrow(() -> new IllegalStateException(
                                "Shipping pricing configuration singleton is missing"
                        ));

        ShippingRateCard rateCard = configuration.getActiveRateCard();

        if (rateCard == null) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    ErrorCode.SHIPPING_PRICING_NOT_CONFIGURED
            );
        }

        validateActiveRateCard(rateCard);

        ShippingScopeRate scopeRate = findScopeRate(rateCard, request);
        ShippingGoodsSurcharge goodsSurcharge =
                findGoodsSurcharge(rateCard, request);
        ShippingWeightSurcharge weightSurcharge =
                findWeightSurcharge(rateCard, request);

        validateScopeRate(rateCard, scopeRate);
        validateSurcharge(rateCard, goodsSurcharge.getAmount());
        validateSurcharge(rateCard, weightSurcharge.getAmount());

        long distanceFee = calculateDistanceFee(
                request.distanceMeters(),
                scopeRate
        );

        long grossShippingFee = addExact(
                rateCard,
                scopeRate.getBaseFee(),
                distanceFee,
                goodsSurcharge.getAmount(),
                weightSurcharge.getAmount()
        );

        return new ShippingQuote(
                rateCard.getId(),
                rateCard.getCode(),
                rateCard.getVersionNumber(),
                rateCard.getCurrency(),
                scopeRate.getBaseFee(),
                distanceFee,
                goodsSurcharge.getAmount(),
                weightSurcharge.getAmount(),
                grossShippingFee,
                calculateReturnFee(grossShippingFee),
                BaseConstant.RETURN_FEE_RATE_PERCENT,
                ShippingFeePayer.SENDER
        );
    }

    private long calculateReturnFee(long grossShippingFee) {
        int rate = BaseConstant.RETURN_FEE_RATE_PERCENT;

        if (grossShippingFee < 0
                || rate < 0
                || rate > BaseConstant.PERCENT_DENOMINATOR) {
            throw new IllegalStateException(
                    "Return fee pricing configuration is invalid"
            );
        }

        return BigDecimal.valueOf(grossShippingFee)
                .multiply(BigDecimal.valueOf(rate))
                .divide(
                        BigDecimal.valueOf(BaseConstant.PERCENT_DENOMINATOR),
                        0,
                        RoundingMode.HALF_UP
                )
                .longValueExact();
    }

    private void validateRequest(ShippingPricingRequest request) {
        if (request == null
                || request.routeScope() == null
                || request.goodsType() == null
                || request.weightTier() == null
                || request.distanceMeters() < 0
                || request.distanceMeters()
                > BaseConstant.SHIPPING_MAX_DISTANCE_METERS) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.SHIPPING_PRICING_REQUEST_INVALID
            );
        }
    }

    private void validateActiveRateCard(ShippingRateCard rateCard) {
        if (rateCard.getStatus() != ShippingRateCardStatus.ACTIVE
                || rateCard.getId() == null
                || rateCard.getCode() == null
                || rateCard.getCode().isBlank()
                || rateCard.getCurrency() == null
                || rateCard.getCurrency().isBlank()) {
            throw invalidRateCard(rateCard);
        }
    }

    private ShippingScopeRate findScopeRate(
            ShippingRateCard rateCard,
            ShippingPricingRequest request
    ) {
        return rateCard.getScopeRates().stream()
                .filter(scope ->
                        scope.getRouteScope() == request.routeScope()
                )
                .findFirst()
                .orElseThrow(() -> invalidRateCard(rateCard));
    }

    private ShippingGoodsSurcharge findGoodsSurcharge(
            ShippingRateCard rateCard,
            ShippingPricingRequest request
    ) {
        return rateCard.getGoodsSurcharges().stream()
                .filter(surcharge ->
                        surcharge.getGoodsType() == request.goodsType()
                )
                .findFirst()
                .orElseThrow(() -> invalidRateCard(rateCard));
    }

    private ShippingWeightSurcharge findWeightSurcharge(
            ShippingRateCard rateCard,
            ShippingPricingRequest request
    ) {
        return rateCard.getWeightSurcharges().stream()
                .filter(surcharge ->
                        surcharge.getWeightTier() == request.weightTier()
                )
                .findFirst()
                .orElseThrow(() -> invalidRateCard(rateCard));
    }

    private void validateScopeRate(
            ShippingRateCard rateCard,
            ShippingScopeRate scopeRate
    ) {
        if (scopeRate.getBaseDistanceMeters() <= 0
                || scopeRate.getBaseDistanceMeters()
                > BaseConstant.SHIPPING_MAX_DISTANCE_METERS
                || isNotAlignedToBillingUnit(
                scopeRate.getBaseDistanceMeters()
        )
                || scopeRate.getBaseFee() < 0) {
            throw invalidRateCard(rateCard);
        }

        List<ShippingDistanceTier> tiers =
                scopeRate.getDistanceTiers().stream()
                        .sorted(Comparator.comparingLong(
                                ShippingDistanceTier::getFromDistanceMeters
                        ))
                        .toList();

        if (tiers.isEmpty()) {
            throw invalidRateCard(rateCard);
        }

        long expectedFrom = scopeRate.getBaseDistanceMeters();

        for (int index = 0; index < tiers.size(); index++) {
            ShippingDistanceTier tier = tiers.get(index);
            boolean last = index == tiers.size() - 1;

            if (tier.getFromDistanceMeters() != expectedFrom
                    || isNotAlignedToBillingUnit(
                    tier.getFromDistanceMeters()
            )
                    || tier.getFeePerStartedKilometer() < 0) {
                throw invalidRateCard(rateCard);
            }

            Long toDistanceMeters = tier.getToDistanceMeters();

            if (toDistanceMeters == null) {
                if (!last) {
                    throw invalidRateCard(rateCard);
                }
                continue;
            }

            if (last
                    || toDistanceMeters
                    <= tier.getFromDistanceMeters()
                    || toDistanceMeters
                    > BaseConstant.SHIPPING_MAX_DISTANCE_METERS
                    || isNotAlignedToBillingUnit(toDistanceMeters)) {
                throw invalidRateCard(rateCard);
            }

            expectedFrom = toDistanceMeters;
        }
    }

    private void validateSurcharge(
            ShippingRateCard rateCard,
            long amount
    ) {
        if (amount < 0) {
            throw invalidRateCard(rateCard);
        }
    }

    private long calculateDistanceFee(
            long distanceMeters,
            ShippingScopeRate scopeRate
    ) {
        if (distanceMeters <= scopeRate.getBaseDistanceMeters()) {
            return 0L;
        }

        List<ShippingDistanceTier> tiers =
                scopeRate.getDistanceTiers().stream()
                        .sorted(Comparator.comparingLong(
                                ShippingDistanceTier::getFromDistanceMeters
                        ))
                        .toList();

        long distanceFee = 0L;

        for (ShippingDistanceTier tier : tiers) {
            long segmentEnd = tier.getToDistanceMeters() == null
                    ? distanceMeters
                    : Math.min(
                    distanceMeters,
                    tier.getToDistanceMeters()
            );

            if (segmentEnd <= tier.getFromDistanceMeters()) {
                continue;
            }

            long segmentMeters = segmentEnd
                    - tier.getFromDistanceMeters();

            long startedKilometers = ceilBillingUnits(segmentMeters);

            long tierFee;

            try {
                tierFee = Math.multiplyExact(
                        startedKilometers,
                        tier.getFeePerStartedKilometer()
                );
                distanceFee = Math.addExact(distanceFee, tierFee);
            } catch (ArithmeticException exception) {
                throw new IllegalStateException(
                        "Shipping fee arithmetic overflow",
                        exception
                );
            }

            if (segmentEnd == distanceMeters) {
                return distanceFee;
            }
        }

        throw new IllegalStateException(
                "Shipping distance tiers do not cover requested distance"
        );
    }

    private long ceilBillingUnits(long distanceMeters) {
        return Math.addExact(
                distanceMeters,
                BaseConstant.SHIPPING_BILLING_UNIT_METERS - 1
        ) / BaseConstant.SHIPPING_BILLING_UNIT_METERS;
    }

    private boolean isNotAlignedToBillingUnit(long distanceMeters) {
        return distanceMeters
                % BaseConstant.SHIPPING_BILLING_UNIT_METERS != 0;
    }

    private long addExact(
            ShippingRateCard rateCard,
            long... amounts
    ) {
        long total = 0L;

        try {
            for (long amount : amounts) {
                total = Math.addExact(total, amount);
            }
            return total;
        } catch (ArithmeticException exception) {
            throw new IllegalStateException(
                    "Shipping fee arithmetic overflow for rate card "
                            + rateCard.getId(),
                    exception
            );
        }
    }

    private IllegalStateException invalidRateCard(
            ShippingRateCard rateCard
    ) {
        return new IllegalStateException(
                "Active shipping rate card configuration is invalid, rateCardId="
                        + rateCard.getId()
        );
    }
}
