package com.project.delivery.cod.api.service;

import com.project.delivery.cod.api.dto.request.RecordCodCollectionCommand;
import com.project.delivery.cod.api.dto.response.CodCollectionSnapshot;

public interface CodCollectionService {

    CodCollectionSnapshot recordSenderCollectionForPickup(
            RecordCodCollectionCommand command);

    CodCollectionSnapshot recordReceiverCollection(
            RecordCodCollectionCommand command);

    CodCollectionSnapshot requireRecordedSenderCollection(
            RecordCodCollectionCommand command
    );


}