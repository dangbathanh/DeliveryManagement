package com.project.delivery.assignment.api.dto.response;

public record ExpectedCashResponse(
        Long advance,
        Long collectFromSender,
        Long collectFromReceiver
) {
}
