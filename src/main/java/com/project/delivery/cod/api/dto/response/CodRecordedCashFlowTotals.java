package com.project.delivery.cod.api.dto.response;

public record CodRecordedCashFlowTotals(
        long recordedCashOutAmount,
        long recordedCashInAmount,
        String currency
) {
}