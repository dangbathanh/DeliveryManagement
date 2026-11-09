package com.project.delivery.cod.api.dto.response;

import com.project.delivery.core.constant.CodReceivableStatus;

public record CodAssignmentCashFlowSnapshot(
        Long orderId,
        Long assignmentId,
        Long shipperId,
        CodReceivableStatus receivableStatus,
        CodAdvanceSnapshot advance,
        CodCollectionSnapshot senderCollection,
        CodCollectionSnapshot receiverCollection,
        CodReturnSnapshot returnCashFlow,
        CodRecordedCashFlowTotals totals
) {
}