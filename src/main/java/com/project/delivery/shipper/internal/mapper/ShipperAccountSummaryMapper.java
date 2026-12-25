package com.project.delivery.shipper.internal.mapper;

import com.project.delivery.shipper.api.dto.response.ShipperAccountSummaryResponse;
import com.project.delivery.shipper.internal.entity.Shipper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ShipperAccountSummaryMapper {

    @Mapping(target = "accountStatus", source = "accessStatus")
    ShipperAccountSummaryResponse toSummary(Shipper shipper);
}
