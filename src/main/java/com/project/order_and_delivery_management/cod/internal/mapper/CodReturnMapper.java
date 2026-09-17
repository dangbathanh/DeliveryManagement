package com.project.order_and_delivery_management.cod.internal.mapper;

import com.project.order_and_delivery_management.cod.api.dto.response.CodReturnSnapshot;
import com.project.order_and_delivery_management.cod.internal.entity.CodReceivable;
import com.project.order_and_delivery_management.cod.internal.entity.CodReturnCollection;
import com.project.order_and_delivery_management.cod.internal.entity.CodReturnReceivable;
import com.project.order_and_delivery_management.cod.internal.repository.CodReturnProjection;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CodReturnMapper {

    @Mapping(target = "returnReceivableId", source = "obligation.id")
    @Mapping(target = "returnCollectionId", source = "collection.id")
    @Mapping(target = "orderId", source = "obligation.orderId")
    @Mapping(target = "assignmentId", source = "obligation.assignmentId")
    @Mapping(target = "shipperId", source = "obligation.shipperId")
    @Mapping(target = "senderCustomerId", source = "receivable.ownerCustomerId")
    @Mapping(target = "advanceId", source = "obligation.advanceId")
    @Mapping(target = "advanceRecoveryAmount", source = "obligation.advanceRecoveryAmount")
    @Mapping(target = "outboundShippingFeeAmount", source = "obligation.outboundShippingFeeAmount")
    @Mapping(target = "returnFeeAmount", source = "obligation.returnFeeAmount")
    @Mapping(target = "totalAmount", source = "obligation.totalAmount")
    @Mapping(target = "currency", source = "obligation.currency")
    @Mapping(target = "startedAt", source = "obligation.startedAt")
    @Mapping(target = "completedAt", source = "obligation.completedAt")
    @Mapping(target = "collectedAt", source = "collection.collectedAt")
    @Mapping(target = "receivableStatus", source = "receivable.status")
    CodReturnSnapshot toSnapshot(
            CodReceivable receivable,
            CodReturnReceivable obligation,
            CodReturnCollection collection
    );

    CodReturnSnapshot toSnapshot(CodReturnProjection projection);

}
