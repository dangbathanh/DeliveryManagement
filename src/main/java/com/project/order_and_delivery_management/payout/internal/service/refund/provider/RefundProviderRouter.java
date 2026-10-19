package com.project.order_and_delivery_management.payout.internal.service.refund.provider;

import com.project.order_and_delivery_management.core.constant.RefundProvider;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderResult;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderSubmission;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class RefundProviderRouter {

    private final List<RefundProviderClient> clients;

    public RefundProviderResult submit(
            RefundProviderSubmission submission
    ) {
        validateSubmission(submission);

        return requireClient(submission.provider())
                .submit(submission);
    }

    public RefundProviderResult get(
            String providerPayoutId,
            RefundProviderSubmission expectedSubmission
    ) {
        validateSubmission(expectedSubmission);

        if (providerPayoutId == null
                || providerPayoutId.isBlank()) {
            throw new IllegalArgumentException(
                    "Provider payout ID is required"
            );
        }

        return requireClient(
                expectedSubmission.provider()
        ).get(
                providerPayoutId,
                expectedSubmission
        );
    }

    public Optional<RefundProviderResult> findByReference(
            RefundProviderSubmission expectedSubmission
    ) {
        validateSubmission(expectedSubmission);

        return requireClient(
                expectedSubmission.provider()
        ).findByReference(expectedSubmission);
    }

    private RefundProviderClient requireClient(
            RefundProvider provider
    ) {
        return clients.stream()
                .filter(candidate ->
                        candidate.supports(provider)
                )
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Refund provider client is unavailable for "
                                + provider
                ));
    }

    private void validateSubmission(
            RefundProviderSubmission submission
    ) {
        if (submission == null
                || submission.provider() == null) {
            throw new IllegalArgumentException(
                    "Refund provider submission is invalid"
            );
        }
    }
}