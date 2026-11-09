package com.project.delivery.commission.internal.mapper;

import com.project.delivery.commission.api.dto.response.AssignmentCommissionSnapshot;
import com.project.delivery.commission.internal.entity.AssignmentCommission;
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