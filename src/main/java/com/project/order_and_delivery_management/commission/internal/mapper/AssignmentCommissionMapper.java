package com.project.order_and_delivery_management.commission.internal.mapper;

import com.project.order_and_delivery_management.commission.api.dto.response.AssignmentCommissionSnapshot;
import com.project.order_and_delivery_management.commission.internal.entity.AssignmentCommission;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AssignmentCommissionMapper {

    @org.mapstruct.Mapping(
            target = "commissionId",
            source = "id"
    )
    AssignmentCommissionSnapshot toSnapshot(
            AssignmentCommission commission
    );
}