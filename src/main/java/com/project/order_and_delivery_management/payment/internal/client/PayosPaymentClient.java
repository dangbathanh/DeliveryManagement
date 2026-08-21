package com.project.order_and_delivery_management.payment.internal.client;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.payment.internal.config.PayosPaymentProperties;
import com.project.order_and_delivery_management.payment.internal.dto.request.PayosCancelPaymentRequest;
import com.project.order_and_delivery_management.payment.internal.dto.request.PayosCreatePaymentRequest;
import com.project.order_and_delivery_management.payment.internal.dto.response.PayosApiResponse;
import com.project.order_and_delivery_management.payment.internal.dto.response.PayosCreatePaymentData;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.PaymentCheckoutResult;
import com.project.order_and_delivery_management.payment.internal.model.PayosPaymentQueryResult;
import com.project.order_and_delivery_management.payment.internal.service.PayosPaymentResponseProcessor;
import com.project.order_and_delivery_management.payment.internal.service.PayosSignatureService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class PayosPaymentClient {

    private static final String CREATE_PAYMENT_PATH =
            "/v2/payment-requests";

    private static final String QUERY_PAYMENT_PATH =
            "/v2/payment-requests/{orderCode}";

    private static final String CANCEL_PAYMENT_PATH =
            "/v2/payment-requests/{orderCode}/cancel";

    @Qualifier("payosRestClient")
    private final RestClient restClient;

    private final PayosPaymentProperties properties;
    private final PayosSignatureService signatureService;
    private final PayosPaymentResponseProcessor responseProcessor;

    public PaymentCheckoutResult createPaymentLink(
            PaymentAttemptReservation reservation
    ) {
        validateReservation(reservation);
        validateCreateAmount(reservation.totalAmount());
        Instant expiresAt = reservation.expiresAt();

        if (expiresAt == null
                || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "Reserved checkout expiry is invalid"
            );
        }

        String description = String.format(
                "PAY%06d",
                Math.floorMod(
                        reservation.attemptId(),
                        1_000_000L
                )
        );

        String signature =
                signatureService.createPaymentRequestSignature(
                        reservation.attemptId(),
                        reservation.totalAmount(),
                        description
                );

        PayosCreatePaymentRequest request =
                new PayosCreatePaymentRequest(
                        reservation.attemptId(),
                        reservation.totalAmount(),
                        description,
                        properties.getCancelUrl(),
                        properties.getReturnUrl(),
                        expiresAt.getEpochSecond(),
                        signature
                );

        PayosApiResponse<PayosCreatePaymentData> response =
                executeCreateRequest(request);

        return responseProcessor.processCreateResponse(
                reservation,
                response,
                expiresAt
        );
    }

    public PayosPaymentQueryResult queryPayment(
            PaymentAttemptReservation reservation
    ) {
        validateReservation(reservation);

        PayosApiResponse<Map<String, Object>> response =
                executeQueryRequest(reservation.attemptId());

        return responseProcessor.processQueryResponse(
                reservation,
                response
        );
    }

    public PayosPaymentQueryResult cancelPaymentLink(
            PaymentAttemptReservation reservation,
            String cancellationReason
    ) {
        validateReservation(reservation);

        String normalizedReason =
                TextNormalizer.trimToNull(cancellationReason);

        if (normalizedReason == null) {
            throw new IllegalArgumentException(
                    "Payment cancellation reason is required"
            );
        }

        PayosCancelPaymentRequest request =
                new PayosCancelPaymentRequest(
                        normalizedReason
                );

        PayosApiResponse<Map<String, Object>> response =
                executeCancelRequest(
                        reservation.attemptId(),
                        request
                );

        /*
         * Cancel response dùng cùng signed payment data với query.
         */
        return responseProcessor.processQueryResponse(
                reservation,
                response
        );
    }

    private PayosApiResponse<PayosCreatePaymentData>
    executeCreateRequest(PayosCreatePaymentRequest request) {
        try {
            PayosApiResponse<PayosCreatePaymentData> response =
                    restClient.post()
                            .uri(CREATE_PAYMENT_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(request)
                            .retrieve()
                            .body(new ParameterizedTypeReference<>() {
                            });

            if (response == null) {
                throw new PaymentProviderException(
                        "payOS returned an empty create response"
                );
            }

            return response;
        } catch (PaymentProviderException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();

            boolean outcomeUncertain =
                    status == 429 || status >= 500;

            /*
             * Không đính kèm exception làm cause vì response body
             * của provider không được log toàn bộ.
             */
            throw new PaymentProviderException(
                    "payOS create request failed with status=" + status,
                    outcomeUncertain
            );
        } catch (ResourceAccessException exception) {
            throw new PaymentProviderException(
                    "payOS create request timed out or could not connect",
                    exception,
                    true
            );
        } catch (RestClientException exception) {
            throw new PaymentProviderException(
                    "payOS create request failed",
                    exception,
                    true
            );
        }
    }

    private PayosApiResponse<Map<String, Object>>
    executeQueryRequest(Long orderCode) {
        try {
            PayosApiResponse<Map<String, Object>> response =
                    restClient.get()
                            .uri(QUERY_PAYMENT_PATH, orderCode)
                            .retrieve()
                            .body(new ParameterizedTypeReference<>() {
                            });

            if (response == null) {
                throw new PaymentProviderException(
                        "payOS returned an empty query response",
                        true
                );
            }

            return response;
        } catch (PaymentProviderException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();

            /*
             * Query thất bại không chứng minh giao dịch chưa thanh toán,
             * kể cả khi provider trả 4xx.
             */
            throw new PaymentProviderException(
                    "payOS query request failed with status=" + status,
                    true
            );
        } catch (ResourceAccessException exception) {
            throw new PaymentProviderException(
                    "payOS query request timed out or could not connect",
                    exception,
                    true
            );
        } catch (RestClientException exception) {
            throw new PaymentProviderException(
                    "payOS query request failed",
                    exception,
                    true
            );
        }
    }

    private PayosApiResponse<Map<String, Object>>
    executeCancelRequest(
            Long orderCode,
            PayosCancelPaymentRequest request
    ) {
        try {
            PayosApiResponse<Map<String, Object>> response =
                    restClient.post()
                            .uri(CANCEL_PAYMENT_PATH, orderCode)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(request)
                            .retrieve()
                            .body(new ParameterizedTypeReference<>() {
                            });

            if (response == null) {
                throw new PaymentProviderException(
                        "payOS returned an empty cancel response",
                        true
                );
            }

            return response;
        } catch (PaymentProviderException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();

            /*
             * HTTP error không chứng minh link chưa bị hủy hoặc chưa paid.
             */
            throw new PaymentProviderException(
                    "payOS cancel request failed with status=" + status,
                    true
            );
        } catch (ResourceAccessException exception) {
            throw new PaymentProviderException(
                    "payOS cancel request timed out or could not connect",
                    exception,
                    true
            );
        } catch (RestClientException exception) {
            throw new PaymentProviderException(
                    "payOS cancel request failed",
                    exception,
                    true
            );
        }
    }

    private void validateReservation(
            PaymentAttemptReservation reservation
    ) {
        if (reservation == null) {
            throw new IllegalArgumentException(
                    "Payment attempt reservation is required"
            );
        }

        if (reservation.provider() != PaymentProvider.PAYOS) {
            throw new IllegalStateException(
                    "Payment Attempt provider must be PAYOS"
            );
        }

        if (reservation.attemptId() == null
                || reservation.attemptId() <= 0) {
            throw new IllegalStateException(
                    "Payment Attempt ID is invalid"
            );
        }

        if (reservation.totalAmount() == null
                || reservation.totalAmount() <= 0) {
            throw new IllegalStateException(
                    "Reserved payment amount is invalid"
            );
        }

        if (!BaseConstant.VND_CURRENCY.equals(
                reservation.currency()
        )) {
            throw new IllegalStateException(
                    "payOS payment currency must be VND"
            );
        }
    }

    private void validateCreateAmount(Long totalAmount) {
        if (totalAmount < properties.getCreateMinAmountVnd()
                || totalAmount > properties.getCreateMaxAmountVnd()) {
            throw new PaymentProviderException(
                    "payOS create amount is outside configured safety range",
                    false
            );
        }
    }

}