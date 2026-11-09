package com.project.delivery.shipper.internal.mapper;

import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;
import com.project.delivery.shipper.internal.repository.ShipperPublicSummaryProjection;
import com.project.delivery.shipper.internal.service.ShipperRatingCalculator;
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