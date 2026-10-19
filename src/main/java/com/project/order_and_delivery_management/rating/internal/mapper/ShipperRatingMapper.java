package com.project.order_and_delivery_management.rating.internal.mapper;

import com.project.order_and_delivery_management.rating.api.dto.response.ShipperRatingResponse;
import com.project.order_and_delivery_management.rating.api.dto.response.ShipperReceivedRatingResponse;
import com.project.order_and_delivery_management.rating.internal.entity.ShipperRating;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRatingStats;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ShipperRatingMapper {

    @Mapping(target = "ratingId", source = "rating.id")
    @Mapping(target = "orderId", source = "rating.orderId")
    @Mapping(target = "assignmentId", source = "rating.assignmentId")
    @Mapping(target = "shipperId", source = "rating.shipperId")
    @Mapping(target = "score", source = "rating.score")
    @Mapping(target = "comment", source = "rating.comment")
    @Mapping(target = "ratedAt", source = "rating.createdAt")
    @Mapping(
            target = "shipperAverageRating",
            source = "stats.averageRating"
    )
    @Mapping(
            target = "shipperRatingCount",
            source = "stats.ratingCount"
    )
    ShipperRatingResponse toResponse(
            ShipperRating rating,
            ShipperRatingStats stats
    );

    @Mapping(target = "ratingId", source = "id")
    @Mapping(target = "ratedAt", source = "createdAt")
    ShipperReceivedRatingResponse toShipperResponse(
            ShipperRating rating
    );

}