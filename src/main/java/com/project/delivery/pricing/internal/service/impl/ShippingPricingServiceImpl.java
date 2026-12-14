package com.project.delivery.pricing.internal.service.impl;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.ShippingRateCardStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.pricing.api.dto.request.ShippingPricingRequest;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.pricing.api.service.ShippingPricingService;
import com.project.delivery.pricing.internal.mapper.ShippingRateCardMapper;
import com.project.delivery.pricing.internal.repository.ShippingPricingConfigurationRepository;
import com.project.delivery.pricing.internal.repository.ShippingRateCardRepository;
import com.project.delivery.pricing.internal.repository.projection.ActiveRateCardView;
import com.project.delivery.pricing.internal.repository.projection.DistanceTierView;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShippingPricingServiceImpl implements ShippingPricingService {

    private final ShippingPricingConfigurationRepository configurationRepository;
    private final ShippingRateCardRepository rateCardRepository;
    private final ShippingRateCardMapper rateCardMapper;

    @Override
    public ShippingQuote calculate(ShippingPricingRequest request) {
        validateRequest(request);

        ActiveRateCardView rateCard = configurationRepository
                .findActiveRateCard(
                        BaseConstant.SHIPPING_PRICING_CONFIGURATION_ID
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        ErrorCode.SHIPPING_PRICING_NOT_CONFIGURED
                ));

        validateActiveRateCard(rateCard);

        List<DistanceTierView> distanceTiers =
                rateCardRepository.findDistanceTiers(rateCard.getId());

        validateDistancePricing(rateCard, distanceTiers);

        long goodsSurcharge = rateCardRepository
                .findGoodsSurchargeAmount(
                        rateCard.getId(),
                        request.goodsType()
                )
                .orElseThrow(() -> invalidRateCard(rateCard));

        long weightSurcharge = rateCardRepository
                .findWeightSurchargeAmount(
                        rateCard.getId(),
                        request.weightTier()
                )
                .orElseThrow(() -> invalidRateCard(rateCard));

        validateSurcharge(rateCard, goodsSurcharge);
        validateSurcharge(rateCard, weightSurcharge);

        long distanceFee = calculateDistanceFee(
                request.distanceMeters(),
                rateCard,
                distanceTiers
        );

        long grossShippingFee = addExact(
                rateCard,
                rateCard.getBaseFee(),
                distanceFee,
                goodsSurcharge,
                weightSurcharge
        );

        return rateCardMapper.toQuote(
                rateCard,
                distanceFee,
                goodsSurcharge,
                weightSurcharge,
                grossShippingFee,
                calculateReturnFee(grossShippingFee)
        );
    }

    private long calculateReturnFee(long grossShippingFee) {
        int rate = BaseConstant.RETURN_FEE_RATE_PERCENT;

        if (grossShippingFee < 0) {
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

    private void validateActiveRateCard(ActiveRateCardView rateCard) {
        if (rateCard.getStatus() != ShippingRateCardStatus.ACTIVE
                || rateCard.getId() == null
                || rateCard.getCode() == null
                || rateCard.getCode().isBlank()
                || rateCard.getCurrency() == null
                || rateCard.getCurrency().isBlank()) {
            throw invalidRateCard(rateCard);
        }
    }

    private void validateDistancePricing(
            ActiveRateCardView rateCard,
            List<DistanceTierView> tiers
    ) {
        if (rateCard.getBaseDistanceMeters() <= 0
                || rateCard.getBaseDistanceMeters()
                > BaseConstant.SHIPPING_MAX_DISTANCE_METERS
                || isNotAlignedToBillingUnit(
                rateCard.getBaseDistanceMeters()
        )
                || rateCard.getBaseFee() < 0) {
            throw invalidRateCard(rateCard);
        }

        if (tiers.isEmpty()) {
            throw invalidRateCard(rateCard);
        }

        long expectedFrom = rateCard.getBaseDistanceMeters();

        for (int index = 0; index < tiers.size(); index++) {
            DistanceTierView tier = tiers.get(index);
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
            ActiveRateCardView rateCard,
            long amount
    ) {
        if (amount < 0) {
            throw invalidRateCard(rateCard);
        }
    }

    private long calculateDistanceFee(
            long distanceMeters,
            ActiveRateCardView rateCard,
            List<DistanceTierView> tiers
    ) {
        if (distanceMeters <= rateCard.getBaseDistanceMeters()) {
            return 0L;
        }

        long distanceFee = 0L;

        for (DistanceTierView tier : tiers) {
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
            ActiveRateCardView rateCard,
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
            ActiveRateCardView rateCard
    ) {
        return new IllegalStateException(
                "Active shipping rate card configuration is invalid, rateCardId="
                        + rateCard.getId()
        );
    }
}
