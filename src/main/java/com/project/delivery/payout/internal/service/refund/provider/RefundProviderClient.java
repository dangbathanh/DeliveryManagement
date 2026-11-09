package com.project.delivery.payout.internal.service.refund.provider;

import com.project.delivery.core.constant.RefundProvider;
import com.project.delivery.payout.internal.model.RefundProviderResult;
import com.project.delivery.payout.internal.model.RefundProviderSubmission;

import java.util.Optional;

public interface RefundProviderClient {

    boolean supports(RefundProvider provider);

    RefundProviderResult submit(
            RefundProviderSubmission submission
    );

    RefundProviderResult get(
            String providerPayoutId,
            RefundProviderSubmission expectedSubmission
    );

    Optional<RefundProviderResult> findByReference(
            RefundProviderSubmission expectedSubmission
    );
}