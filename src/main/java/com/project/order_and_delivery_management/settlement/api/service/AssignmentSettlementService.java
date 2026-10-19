package com.project.order_and_delivery_management.settlement.api.service;

import com.project.order_and_delivery_management.settlement.api.dto.request.SettleAssignmentCommand;
import com.project.order_and_delivery_management.settlement.api.dto.response.AssignmentSettlementSnapshot;

public interface AssignmentSettlementService {

    AssignmentSettlementSnapshot settle(
            SettleAssignmentCommand command
    );
}