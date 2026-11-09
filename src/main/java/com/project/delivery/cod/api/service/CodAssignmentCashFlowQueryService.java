package com.project.delivery.cod.api.service;

import com.project.delivery.cod.api.dto.request.CodAssignmentCashFlowQuery;
import com.project.delivery.cod.api.dto.response.CodAssignmentCashFlowSnapshot;

import java.util.Collection;
import java.util.Map;

public interface CodAssignmentCashFlowQueryService {

    Map<Long, CodAssignmentCashFlowSnapshot> getForAssignments(
            Collection<CodAssignmentCashFlowQuery> assignments
    );
}