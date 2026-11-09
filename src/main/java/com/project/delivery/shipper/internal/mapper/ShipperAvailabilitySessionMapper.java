package com.project.delivery.shipper.internal.mapper;

import com.project.delivery.shipper.api.dto.response.ShipperAvailabilitySessionResponse;
import com.project.delivery.shipper.internal.entity.ShipperAvailabilitySession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface ShipperAvailabilitySessionMapper {

    @Mapping(target = "sessionId", source = "id")
    @Mapping(
            target = "durationSeconds",
            source = "durationMillis",
            qualifiedByName = "toSeconds"
    )
    ShipperAvailabilitySessionResponse toResponse(
            ShipperAvailabilitySession session
    );

    @Named("toSeconds")
    default Long toSeconds(Long durationMillis) {
        if (durationMillis == null) {
            return null;
        }

        return durationMillis / 1_000;
    }
}