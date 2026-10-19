package com.project.order_and_delivery_management.settlement.internal.mapper;

import com.project.order_and_delivery_management.settlement.api.dto.response.AssignmentSettlementSnapshot;
import com.project.order_and_delivery_management.settlement.internal.entity.AssignmentSettlement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AssignmentSettlementMapper {

    @Mapping(target = "settlementId", source = "id")
    AssignmentSettlementSnapshot toSnapshot(
            AssignmentSettlement settlement
    );
}