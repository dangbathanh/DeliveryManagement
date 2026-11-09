package com.project.delivery.payment.internal.dto.response;

public record PayosPaymentTransactionData(
        String reference,
        Long amount,
        String accountNumber,
        String description,
        String transactionDateTime,
        String virtualAccountName,
        String virtualAccountNumber,
        String counterAccountBankId,
        String counterAccountBankName,
        String counterAccountName,
        String counterAccountNumber
) {
}