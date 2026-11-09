package com.project.delivery.payout.internal.mapper;

import com.project.delivery.payout.internal.entity.RefundDisbursement;
import com.project.delivery.payout.internal.model.RefundProviderSubmission;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RefundDisbursementMapper {

    default RefundProviderSubmission toSubmission(
            RefundDisbursement disbursement,
            String accountNumber
    ) {
        if (disbursement == null) {
            throw new IllegalArgumentException(
                    "Refund disbursement is required"
            );
        }

        if (accountNumber == null
                || accountNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Destination account number is required"
            );
        }

        return new RefundProviderSubmission(
                disbursement.getId(),
                disbursement.getRefundId(),
                disbursement.getProvider(),
                disbursement.getProviderReference(),
                disbursement.getProviderIdempotencyKey(),
                disbursement.getAmount(),
                disbursement.getCurrency(),
                disbursement.getDestinationBankBin(),
                accountNumber
        );
    }
}