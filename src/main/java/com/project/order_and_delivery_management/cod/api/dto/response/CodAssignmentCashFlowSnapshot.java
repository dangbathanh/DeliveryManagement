package com.project.order_and_delivery_management.cod.api.dto.response;

import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;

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