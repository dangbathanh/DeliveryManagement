package com.project.order_and_delivery_management.payout.internal.service.refund.provider;

import com.project.order_and_delivery_management.core.constant.RefundProvider;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderResult;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderSubmission;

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