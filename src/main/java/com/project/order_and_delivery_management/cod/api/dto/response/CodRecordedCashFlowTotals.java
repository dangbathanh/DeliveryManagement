package com.project.order_and_delivery_management.cod.api.dto.response;

public record CodRecordedCashFlowTotals(
        long recordedCashOutAmount,
        long recordedCashInAmount,
        String currency
) {
}