package com.project.delivery.assignment.api.dto.response;

import java.util.List;

public record AssignmentCashFlowResponse(
        List<AssignmentCashEntryResponse> entries,
        long cashOutAmount,
        long cashInAmount
) {
}
