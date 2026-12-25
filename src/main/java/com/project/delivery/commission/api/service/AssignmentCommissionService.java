package com.project.delivery.commission.api.service;

import com.project.delivery.commission.api.dto.request.HoldAssignmentCommissionCommand;
import com.project.delivery.commission.api.dto.request.SettleAssignmentCommissionCommand;
import com.project.delivery.commission.api.dto.response.AssignmentCommissionSnapshot;

public interface AssignmentCommissionService {

    long calculateCommission(long commissionBaseAmount);

    void hold(HoldAssignmentCommissionCommand command);

    AssignmentCommissionSnapshot capture(
            SettleAssignmentCommissionCommand command
    );

    void release(SettleAssignmentCommissionCommand command);

    void replace(
            SettleAssignmentCommissionCommand previous,
            HoldAssignmentCommissionCommand next
    );
}