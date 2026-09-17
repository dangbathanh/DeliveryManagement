package com.project.order_and_delivery_management.cod.api.service;

import com.project.order_and_delivery_management.cod.api.dto.request.InitCodReceivableCommand;
import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodAdvanceCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodAdvanceSnapshot;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;

import java.time.Instant;

public interface CodReceivableService {

    void initForOrder(
            InitCodReceivableCommand command
    );

    void cancelForOrder(
            Long orderId,
            Instant cancelledAt
    );

    CodReceivableStatus requireReadyForDeliveryCompletion(Long orderId);

}