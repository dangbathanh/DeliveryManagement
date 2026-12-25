package com.project.delivery.shipper.internal.mapper;

import com.project.delivery.shipper.api.dto.response.ShipperProfileResponse;
import com.project.delivery.shipper.internal.entity.Shipper;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ShipperProfileMapper {

    ShipperProfileResponse toResponse(Shipper shipper);
}
