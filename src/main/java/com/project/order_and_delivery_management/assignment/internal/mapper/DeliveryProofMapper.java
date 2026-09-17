package com.project.order_and_delivery_management.assignment.internal.mapper;

import com.project.order_and_delivery_management.assignment.api.dto.response.DeliveryProofMetadataResponse;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryProof;
import com.project.order_and_delivery_management.assignment.internal.model.DeliveryProofSnapshot;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DeliveryProofMapper {

    @Mapping(target = "proofId", source = "id")
    DeliveryProofSnapshot toSnapshot(DeliveryProof proof);

    @Mapping(target = "proofId", source = "id")
    DeliveryProofMetadataResponse toMetadataResponse(
            DeliveryProof proof
    );

}