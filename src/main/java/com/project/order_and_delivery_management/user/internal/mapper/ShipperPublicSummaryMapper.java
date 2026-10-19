package com.project.order_and_delivery_management.user.internal.mapper;

import com.project.order_and_delivery_management.user.api.dto.response.ShipperPublicSummary;
import com.project.order_and_delivery_management.user.internal.repository.ShipperPublicSummaryProjection;
import com.project.order_and_delivery_management.user.internal.service.ShipperRatingCalculator;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface ShipperPublicSummaryMapper {

    @Mapping(
            target = "rating",
            source = ".",
            qualifiedByName = "calculateRating"
    )
    ShipperPublicSummary toSummary(
            ShipperPublicSummaryProjection source
    );

    @Named("calculateRating")
    default BigDecimal calculateRating(
            ShipperPublicSummaryProjection source
    ) {
        if (source == null) {
            return null;
        }

        return ShipperRatingCalculator.calculate(
                source.getRatingScoreTotal(),
                source.getRatingCount()
        );
    }
}