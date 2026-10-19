package com.project.order_and_delivery_management.payout.internal.mapper;

import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutSubmission;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderSubmission;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RefundPayosMapper {

    default PayosPayoutSubmission toSubmission(
            RefundProviderSubmission submission
    ) {
        if (submission == null) {
            throw new IllegalArgumentException(
                    "Refund provider submission is required"
            );
        }

        return new PayosPayoutSubmission(
                submission.refundId(),
                submission.providerReference(),
                submission.providerIdempotencyKey(),
                submission.amount(),
                refundDescription(submission.refundId()),
                submission.bankBin(),
                submission.accountNumber()
        );
    }

    private String refundDescription(Long refundId) {
        if (refundId == null || refundId <= 0) {
            throw new IllegalArgumentException(
                    "Refund ID must be greater than zero"
            );
        }

        return "Hoan phi don " + refundId;
    }
}