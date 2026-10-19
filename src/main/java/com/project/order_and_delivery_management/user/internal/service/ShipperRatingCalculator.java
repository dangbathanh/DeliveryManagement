package com.project.order_and_delivery_management.user.internal.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ShipperRatingCalculator {

    private ShipperRatingCalculator() {
    }

    public static BigDecimal calculate(
            Long ratingScoreTotal,
            Integer ratingCount
    ) {
        if (ratingScoreTotal == null || ratingCount == null) {
            throw new IllegalStateException(
                    "Shipper rating aggregate is incomplete"
            );
        }

        if (ratingCount < 0
                || ratingScoreTotal < 0
                || ratingScoreTotal > (long) ratingCount * 5) {
            throw new IllegalStateException(
                    "Shipper rating aggregate is invalid"
            );
        }

        if (ratingCount == 0) {
            return null;
        }

        return BigDecimal.valueOf(ratingScoreTotal)
                .divide(
                        BigDecimal.valueOf(ratingCount),
                        2,
                        RoundingMode.HALF_UP
                );
    }
}