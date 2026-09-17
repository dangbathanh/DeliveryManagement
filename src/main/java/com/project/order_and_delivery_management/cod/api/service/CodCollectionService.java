package com.project.order_and_delivery_management.cod.api.service;

import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodCollectionCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodCollectionSnapshot;

public interface CodCollectionService {

    CodCollectionSnapshot recordSenderCollectionForPickup(
            RecordCodCollectionCommand command);

    CodCollectionSnapshot recordReceiverCollection(
            RecordCodCollectionCommand command);

    CodCollectionSnapshot requireRecordedSenderCollection(
            RecordCodCollectionCommand command
    );


}