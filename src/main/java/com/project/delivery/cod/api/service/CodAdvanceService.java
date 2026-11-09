package com.project.delivery.cod.api.service;

import com.project.delivery.cod.api.dto.request.RecordCodAdvanceCommand;
import com.project.delivery.cod.api.dto.response.CodAdvanceSnapshot;

public interface CodAdvanceService {

    CodAdvanceSnapshot recordForPickup(
            RecordCodAdvanceCommand command
    );

    CodAdvanceSnapshot requireRecordedForPickup(RecordCodAdvanceCommand command);

}