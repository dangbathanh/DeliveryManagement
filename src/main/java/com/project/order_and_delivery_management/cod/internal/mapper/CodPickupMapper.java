package com.project.order_and_delivery_management.cod.internal.mapper;

import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodAdvanceCommand;
import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodCollectionCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodAdvanceSnapshot;
import com.project.order_and_delivery_management.cod.api.dto.response.CodCollectionSnapshot;
import com.project.order_and_delivery_management.cod.internal.entity.CodAdvance;
import com.project.order_and_delivery_management.cod.internal.entity.CodCollection;
import com.project.order_and_delivery_management.cod.internal.entity.CodReceivable;
import com.project.order_and_delivery_management.core.constant.CodCollectionPayer;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CodPickupMapper {

    @Mapping(target = "advanceId", source = "id")
    CodAdvanceSnapshot toAdvance(CodAdvance advance);

    @Mapping(target = "advanceId", ignore = true)
    @Mapping(target = "orderId", source = "command.orderId")
    @Mapping(target = "assignmentId", source = "command.assignmentId")
    @Mapping(target = "shipperId", source = "command.shipperId")
    @Mapping(target = "amount", constant = "0L")
    @Mapping(target = "currency", source = "receivable.currency")
    @Mapping(target = "advancedAt", ignore = true)
    CodAdvanceSnapshot noAdvance(
            RecordCodAdvanceCommand command,
            CodReceivable receivable
    );

    @Mapping(target = "collectionId", source = "collection.id")
    @Mapping(target = "receivableStatus", source = "receivableStatus")
    CodCollectionSnapshot toCollection(
            CodCollection collection,
            CodReceivableStatus receivableStatus
    );

    @Mapping(target = "collectionId", ignore = true)
    @Mapping(target = "orderId", source = "command.orderId")
    @Mapping(target = "assignmentId", source = "command.assignmentId")
    @Mapping(target = "shipperId", source = "command.shipperId")
    @Mapping(target = "payer", source = "payer")
    @Mapping(target = "amount", constant = "0L")
    @Mapping(target = "currency", source = "receivable.currency")
    @Mapping(target = "collectedAt", ignore = true)
    @Mapping(target = "receivableStatus", source = "receivable.status")
    CodCollectionSnapshot noCollection(
            RecordCodCollectionCommand command,
            CodReceivable receivable,
            CodCollectionPayer payer
    );
}