package com.project.delivery.rating.internal.mapper;

import com.project.delivery.rating.api.dto.response.ShipperRatingResponse;
import com.project.delivery.rating.api.dto.response.ShipperReceivedRatingResponse;
import com.project.delivery.rating.internal.entity.ShipperRating;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShipperRatingMapperTest {

    private static final Instant NOW = Instant.parse("2026-12-25T03:00:00Z");

    private final ShipperRatingMapper mapper = Mappers.getMapper(ShipperRatingMapper.class);

    @Test
    void responses_containOnlyFieldsForEachReader() {
        ShipperRating rating = ShipperRating.create(1L, 2L, 3L, 4L, 5, "Good");
        rating.setId(9L);
        rating.setCreatedAt(NOW);

        assertEquals(new ShipperRatingResponse(5, "Good", NOW), mapper.toResponse(rating));
        assertEquals(new ShipperReceivedRatingResponse(9L, 2L, 5, "Good", NOW), mapper.toShipperResponse(rating));
    }
}
