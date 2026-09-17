package com.project.order_and_delivery_management.cod.api.service;

import com.project.order_and_delivery_management.cod.api.dto.request.CodAssignmentCashFlowQuery;
import com.project.order_and_delivery_management.cod.api.dto.response.CodAssignmentCashFlowSnapshot;

import java.util.Collection;
import java.util.Map;

public interface CodAssignmentCashFlowQueryService {

    Map<Long, CodAssignmentCashFlowSnapshot> getForAssignments(
            Collection<CodAssignmentCashFlowQuery> assignments
    );
}