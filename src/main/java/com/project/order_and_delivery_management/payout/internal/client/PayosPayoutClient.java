package com.project.order_and_delivery_management.payout.internal.client;

import com.project.order_and_delivery_management.core.exception.PayoutProviderException;
import com.project.order_and_delivery_management.payout.internal.dto.request.PayosCreatePayoutRequest;
import com.project.order_and_delivery_management.payout.internal.dto.response.PayosPayoutApiResponse;
import com.project.order_and_delivery_management.payout.internal.dto.response.PayosPayoutData;
import com.project.order_and_delivery_management.payout.internal.dto.response.PayosPayoutListData;
import com.project.order_and_delivery_management.payout.internal.mapper.PayosPayoutRequestMapper;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutResult;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutSubmission;
import com.project.order_and_delivery_management.payout.internal.service.payos.PayoutResponseProcessor;
import com.project.order_and_delivery_management.payout.internal.service.payos.PayoutSignatureService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Optional;

@Component
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${payout.enabled:false}' == 'true'"
                + " or ("
                + "'${refund.enabled:false}' == 'true'"
                + " and "
                + "'${refund.provider:MOCK}'"
                + " == 'PAYOS_PAYOUT'"
                + ")"
)
public class PayosPayoutClient {

    private static final String PAYOUT_PATH = "/v1/payouts";

    @Qualifier("payosPayoutRestClient")
    private final RestClient restClient;

    private final PayoutSignatureService signatureService;
    private final PayoutResponseProcessor responseProcessor;
    private final PayosPayoutRequestMapper requestMapper;

    public PayosPayoutResult createPayout(
            PayosPayoutSubmission submission
    ) {
        validateSubmission(submission);

        PayosCreatePayoutRequest request =
                requestMapper.toRequest(submission);

        String signature =
                signatureService.createSignature(request);

        PayosPayoutApiResponse<PayosPayoutData> response =
                executeCreateRequest(
                        submission.getIdempotencyKey(),
                        signature,
                        request
                );

        return responseProcessor.process(request, response);
    }

    public PayosPayoutResult getPayout(
            String payoutId,
            PayosPayoutSubmission expectedSubmission
    ) {
        requireText(payoutId, "Provider payout ID");

        validateSubmission(expectedSubmission);

        PayosCreatePayoutRequest expectedRequest =
                requestMapper.toRequest(expectedSubmission);

        try {
            PayosPayoutApiResponse<PayosPayoutData> response =
                    restClient.get()
                            .uri(
                                    PAYOUT_PATH
                                            + "/{payoutId}",
                                    payoutId
                            )
                            .retrieve()
                            .body(
                                    new ParameterizedTypeReference<>() {
                                    }
                            );

            return responseProcessor.processLookup(
                    expectedRequest,
                    response
            );
        } catch (PayoutProviderException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            throw lookupFailure(
                    "payOS payout lookup failed with status="
                            + exception.getStatusCode().value(),
                    exception
            );
        } catch (ResourceAccessException exception) {
            throw lookupFailure(
                    "payOS payout lookup timed out"
                            + " or could not connect",
                    exception
            );
        } catch (RestClientException exception) {
            throw lookupFailure(
                    "payOS payout lookup failed",
                    exception
            );
        }
    }

    public Optional<PayosPayoutResult> findByReference(
            PayosPayoutSubmission expectedSubmission
    ) {
        validateSubmission(expectedSubmission);

        PayosCreatePayoutRequest expectedRequest =
                requestMapper.toRequest(expectedSubmission);

        try {
            PayosPayoutApiResponse<PayosPayoutListData> response =
                    restClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path(PAYOUT_PATH)
                                    .queryParam("limit", 2)
                                    .queryParam("offset", 0)
                                    .queryParam(
                                            "referenceId",
                                            expectedSubmission
                                                    .getProviderReference()
                                    )
                                    .build()
                            )
                            .retrieve()
                            .body(
                                    new ParameterizedTypeReference<>() {
                                    }
                            );

            return responseProcessor.processSearch(
                    expectedRequest,
                    response
            );
        } catch (PayoutProviderException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            throw lookupFailure(
                    "payOS payout search failed with status="
                            + exception.getStatusCode().value(),
                    exception
            );
        } catch (ResourceAccessException exception) {
            throw lookupFailure(
                    "payOS payout search timed out"
                            + " or could not connect",
                    exception
            );
        } catch (RestClientException exception) {
            throw lookupFailure(
                    "payOS payout search failed",
                    exception
            );
        }
    }

    private PayosPayoutApiResponse<PayosPayoutData>
    executeCreateRequest(
            String idempotencyKey,
            String signature,
            PayosCreatePayoutRequest request
    ) {
        try {
            PayosPayoutApiResponse<PayosPayoutData> response =
                    restClient.post()
                            .uri(PAYOUT_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header(
                                    "x-idempotency-key",
                                    idempotencyKey
                            )
                            .header(
                                    "x-signature",
                                    signature
                            )
                            .body(request)
                            .retrieve()
                            .body(
                                    new ParameterizedTypeReference<>() {
                                    }
                            );

            if (response == null) {
                throw new PayoutProviderException(
                        "payOS returned an empty payout response",
                        true
                );
            }

            return response;
        } catch (PayoutProviderException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();

            boolean outcomeUncertain =
                    status == 429 || status >= 500;

            throw new PayoutProviderException(
                    "payOS payout request failed with status="
                            + status,
                    outcomeUncertain
            );
        } catch (ResourceAccessException exception) {
            throw new PayoutProviderException(
                    "payOS payout request timed out"
                            + " or could not connect",
                    exception,
                    true
            );
        } catch (RestClientException exception) {
            throw new PayoutProviderException(
                    "payOS payout request failed",
                    exception,
                    true
            );
        }
    }

    private PayoutProviderException lookupFailure(
            String message,
            Throwable cause
    ) {
        /*
         * Mọi lỗi tra cứu đều là không chắc chắn.
         * Không được dùng lỗi GET để kết luận payout thất bại.
         */
        return new PayoutProviderException(
                message,
                cause,
                true
        );
    }

    private void validateSubmission(
            PayosPayoutSubmission submission
    ) {
        boolean valid =
                submission != null
                        && submission.getSourceId() != null
                        && submission.getSourceId() > 0
                        && hasText(
                        submission.getProviderReference()
                )
                        && hasText(
                        submission.getIdempotencyKey()
                )
                        && submission.getAmount() != null
                        && submission.getAmount() > 0
                        && hasText(submission.getDescription())
                        && hasText(submission.getBankBin())
                        && hasText(
                        submission.getAccountNumber()
                );

        if (!valid) {
            throw new IllegalArgumentException(
                    "payOS payout submission is invalid"
            );
        }
    }

    private void requireText(
            String value,
            String name
    ) {
        if (!hasText(value)) {
            throw new IllegalArgumentException(
                    name + " is required"
            );
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}