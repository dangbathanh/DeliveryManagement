package com.project.delivery.settlement.api.service;

import com.project.delivery.settlement.api.dto.request.SettleAssignmentCommand;
import com.project.delivery.settlement.api.dto.response.AssignmentSettlementSnapshot;

public interface AssignmentSettlementService {

    AssignmentSettlementSnapshot settle(
            SettleAssignmentCommand command
    );
}