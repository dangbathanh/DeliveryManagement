package com.project.delivery.settlement.internal.mapper;

import com.project.delivery.settlement.api.dto.response.AssignmentSettlementSnapshot;
import com.project.delivery.settlement.internal.entity.AssignmentSettlement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AssignmentSettlementMapper {

    @Mapping(target = "settlementId", source = "id")
    AssignmentSettlementSnapshot toSnapshot(
            AssignmentSettlement settlement
    );
}