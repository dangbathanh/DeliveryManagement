package com.project.order_and_delivery_management.cod.api.service;

import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodAdvanceCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodAdvanceSnapshot;

public interface CodAdvanceService {

    CodAdvanceSnapshot recordForPickup(
            RecordCodAdvanceCommand command
    );

    CodAdvanceSnapshot requireRecordedForPickup(RecordCodAdvanceCommand command);

}