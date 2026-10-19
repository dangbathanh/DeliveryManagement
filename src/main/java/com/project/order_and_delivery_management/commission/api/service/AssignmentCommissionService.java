package com.project.order_and_delivery_management.commission.api.service;

import com.project.order_and_delivery_management.commission.api.dto.request.HoldAssignmentCommissionCommand;
import com.project.order_and_delivery_management.commission.api.dto.request.SettleAssignmentCommissionCommand;
import com.project.order_and_delivery_management.commission.api.dto.response.AssignmentCommissionSnapshot;

public interface AssignmentCommissionService {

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