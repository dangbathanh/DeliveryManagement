package com.project.order_and_delivery_management.payout.internal.dto.response;

public record PayosPayoutTransactionData(
        String id,
        String referenceId,
        Long amount,
        String description,
        String toBin,
        String toAccountNumber,
        String toAccountName,
        String reference,
        String transactionDatetime,
        String errorMessage,
        String errorCode,
        String state
) {

    @Override
    public String toString() {
        return "PayosPayoutTransactionData["
                + "id=" + id
                + ", referenceId=" + referenceId
                + ", amount=" + amount
                + ", description=" + description
                + ", toBin=" + toBin
                + ", toAccountNumber=REDACTED"
                + ", toAccountName=REDACTED"
                + ", state=" + state
                + "]";
    }
}