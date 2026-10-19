package com.project.order_and_delivery_management.payout.internal.service.security;

import lombok.experimental.UtilityClass;

@UtilityClass
public class PayoutEncryptionContext {

    private static final String ACCOUNT_PREFIX =
            "PAYOUT_ACCOUNT:";

    private static final String WITHDRAWAL_PREFIX =
            "WITHDRAWAL:";

    private static final String CUSTOMER_REFUND_ACCOUNT_PREFIX =
            "CUSTOMER_REFUND_ACCOUNT:";

    private static final String REFUND_DISBURSEMENT_PREFIX =
            "REFUND_DISBURSEMENT:";

    public static String forAccount(Long shipperId) {
        requirePositiveId(shipperId, "Shipper ID");
        return ACCOUNT_PREFIX + shipperId;
    }

    public static String forWithdrawal(
            String providerReference
    ) {
        requireText(
                providerReference,
                "Provider reference"
        );

        return WITHDRAWAL_PREFIX + providerReference;
    }

    public static String forCustomerRefundAccount(
            Long customerId
    ) {
        requirePositiveId(customerId, "Customer ID");

        return CUSTOMER_REFUND_ACCOUNT_PREFIX
                + customerId;
    }

    public static String forRefundDisbursement(
            String providerReference
    ) {
        requireText(
                providerReference,
                "Provider reference"
        );

        return REFUND_DISBURSEMENT_PREFIX
                + providerReference;
    }

    private static void requirePositiveId(
            Long id,
            String fieldName
    ) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }

    private static void requireText(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }
    }
}