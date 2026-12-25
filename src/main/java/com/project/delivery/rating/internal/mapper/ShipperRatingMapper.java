package com.project.delivery.rating.internal.mapper;

import com.project.delivery.rating.api.dto.response.ShipperRatingResponse;
import com.project.delivery.rating.api.dto.response.ShipperReceivedRatingResponse;
import com.project.delivery.rating.internal.entity.ShipperRating;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ShipperRatingMapper {

    @Mapping(target = "ratedAt", source = "createdAt")
    ShipperRatingResponse toResponse(ShipperRating rating);

    @Mapping(target = "ratingId", source = "id")
    @Mapping(target = "ratedAt", source = "createdAt")
    ShipperReceivedRatingResponse toShipperResponse(
            ShipperRating rating
    );

}