package com.project.delivery.payout.internal.mapper;

import com.project.delivery.payout.internal.dto.request.PayosCreatePayoutRequest;
import com.project.delivery.payout.internal.model.PayosPayoutSubmission;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PayosPayoutRequestMapper {

    default PayosCreatePayoutRequest toRequest(
            PayosPayoutSubmission submission
    ) {
        if (submission == null) {
            throw new IllegalArgumentException(
                    "payOS payout submission is required"
            );
        }

        return new PayosCreatePayoutRequest(
                submission.getProviderReference(),
                submission.getAmount(),
                submission.getDescription(),
                submission.getBankBin(),
                submission.getAccountNumber()
        );
    }
}