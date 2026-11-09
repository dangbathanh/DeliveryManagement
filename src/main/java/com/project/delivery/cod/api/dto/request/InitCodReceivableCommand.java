package com.project.delivery.cod.api.dto.request;

public record InitCodReceivableCommand(
        Long orderId,
        Long ownerCustomerId,
        Long receiverCustomerId,
        Long expectedAdvanceAmount,
        Long expectedSenderCollectionAmount,
        Long expectedReceiverCollectionAmount,
        String currency
) {
}