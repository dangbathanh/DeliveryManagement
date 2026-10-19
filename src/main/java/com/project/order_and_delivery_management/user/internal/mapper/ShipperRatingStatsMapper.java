package com.project.order_and_delivery_management.user.internal.mapper;

import com.project.order_and_delivery_management.user.api.dto.response.ShipperRatingStats;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.service.ShipperRatingCalculator;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface ShipperRatingStatsMapper {

    @Mapping(target = "shipperId", source = "id")
    @Mapping(
            target = "averageRating",
            source = ".",
            qualifiedByName = "calculateAverageRating"
    )
    ShipperRatingStats toStats(Shipper shipper);

    @Named("calculateAverageRating")
    default BigDecimal calculateAverageRating(Shipper shipper) {
        if (shipper == null) {
            return null;
        }

        return ShipperRatingCalculator.calculate(
                shipper.getRatingScoreTotal(),
                shipper.getRatingCount()
        );
    }
}