package com.project.delivery.cod.api.service;

import com.project.delivery.cod.api.dto.request.InitCodReceivableCommand;
import com.project.delivery.core.constant.CodReceivableStatus;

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