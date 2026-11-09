package com.project.delivery.shipper.internal.mapper;

import com.project.delivery.shipper.api.model.ShipperRestrictionResult;
import com.project.delivery.shipper.internal.entity.Shipper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ShipperRestrictionMapper {

    @Mapping(target = "shipperId", source = "id")
    ShipperRestrictionResult toResult(Shipper shipper);
}
