package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.payment.internal.config.PayosPaymentProperties;
import com.project.order_and_delivery_management.payment.internal.dto.response.PayosApiResponse;
import com.project.order_and_delivery_management.payment.internal.dto.response.PayosCreatePaymentData;
import com.project.order_and_delivery_management.payment.internal.dto.response.PayosPaymentTransactionData;
import com.project.order_and_delivery_management.payment.internal.dto.response.PayosQueryPaymentData;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.PaymentCheckoutResult;
import com.project.order_and_delivery_management.payment.internal.model.PayosPaymentQueryResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PayosPaymentResponseProcessor {

    private static final String SUCCESS_CODE = "00";
    private static final String PENDING_STATUS = "PENDING";

    private final PayosPaymentProperties properties;
    private final PayosSignatureService signatureService;
    private final ObjectMapper objectMapper;

    public PaymentCheckoutResult processCreateResponse(
            PaymentAttemptReservation reservation,
            PayosApiResponse<PayosCreatePaymentData> response,
            Instant expiresAt
    ) {
        requireSuccessfulCreateResponse(response);

        PayosCreatePaymentData data = response.data();

        String paymentLinkId =
                TextNormalizer.trimToNull(
                        data.paymentLinkId()
                );

        String checkoutUrl =
                TextNormalizer.trimToNull(
                        data.checkoutUrl()
                );

        validateCreateData(
                reservation,
                data,
                paymentLinkId,
                checkoutUrl
        );

        return new PaymentCheckoutResult(
                paymentLinkId,
                checkoutUrl,
                expiresAt
        );
    }

    public PayosPaymentQueryResult processQueryResponse(
            PaymentAttemptReservation reservation,
            PayosApiResponse<Map<String, Object>> response
    ) {
        Map<String, Object> rawData =
                requireVerifiedQueryData(response);

        PayosQueryPaymentData data =
                deserializeQueryData(rawData);

        PayosQueryPaymentData normalizedData =
                normalizeAndValidateQueryData(
                        reservation,
                        data
                );

        return toQueryResult(normalizedData);
    }

    private void requireSuccessfulCreateResponse(
            PayosApiResponse<PayosCreatePaymentData> response
    ) {
        if (response == null) {
            throw invalidCreateResponse();
        }

        if (!SUCCESS_CODE.equals(response.code())) {
            throw new PaymentProviderException(
                    "payOS rejected create request with code="
                            + response.code(),
                    false
            );
        }

        if (response.data() == null) {
            throw invalidCreateResponse();
        }
    }

    private void validateCreateData(
            PaymentAttemptReservation reservation,
            PayosCreatePaymentData data,
            String paymentLinkId,
            String checkoutUrl
    ) {
        boolean matches =
                Objects.equals(
                        data.orderCode(),
                        reservation.attemptId()
                )
                        && Objects.equals(
                        data.amount(),
                        reservation.totalAmount()
                )
                        && BaseConstant.VND_CURRENCY.equals(
                        data.currency()
                )
                        && PENDING_STATUS.equals(data.status())
                        && paymentLinkId != null
                        && paymentLinkId.length() <= 64
                        && checkoutUrl != null;

        if (!matches) {
            throw invalidCreateResponse();
        }
    }

    private Map<String, Object> requireVerifiedQueryData(
            PayosApiResponse<Map<String, Object>> response
    ) {
        if (response == null) {
            throw invalidQueryResponse();
        }

        if (!SUCCESS_CODE.equals(response.code())) {
            throw new PaymentProviderException(
                    "payOS query failed with code="
                            + response.code(),
                    true
            );
        }

        Map<String, Object> rawData = response.data();

        boolean verified =
                rawData != null
                        && !rawData.isEmpty()
                        && signatureService
                        .isValidPaymentDataSignature(
                                rawData,
                                response.signature()
                        );

        if (!verified) {
            throw invalidQueryResponse();
        }

        return rawData;
    }

    private PayosQueryPaymentData deserializeQueryData(
            Map<String, Object> rawData
    ) {
        try {
            PayosQueryPaymentData data =
                    objectMapper.convertValue(
                            rawData,
                            PayosQueryPaymentData.class
                    );

            if (data == null) {
                throw invalidQueryResponse();
            }

            return data;
        } catch (PaymentProviderException exception) {
            throw exception;
        } catch (IllegalArgumentException exception) {
            throw invalidQueryResponse();
        }
    }

    private PayosQueryPaymentData
    normalizeAndValidateQueryData(
            PaymentAttemptReservation reservation,
            PayosQueryPaymentData data
    ) {
        String paymentLinkId =
                TextNormalizer.trimToNull(data.id());

        String status =
                TextNormalizer.trimToNull(data.status());

        String storedPaymentLinkId =
                TextNormalizer.trimToNull(
                        reservation.providerPaymentLinkId()
                );

        List<PayosPaymentTransactionData> transactions =
                copyTransactions(data.transactions());

        validateQueryData(
                reservation,
                data,
                paymentLinkId,
                storedPaymentLinkId,
                status
        );

        return new PayosQueryPaymentData(
                paymentLinkId,
                data.orderCode(),
                data.amount(),
                data.amountPaid(),
                data.amountRemaining(),
                status,
                data.createdAt(),
                transactions,
                data.cancellationReason(),
                data.canceledAt()
        );
    }

    private List<PayosPaymentTransactionData> copyTransactions(
            List<PayosPaymentTransactionData> transactions
    ) {
        try {
            return transactions == null
                    ? List.of()
                    : List.copyOf(transactions);
        } catch (RuntimeException exception) {
            throw invalidQueryResponse();
        }
    }

    private void validateQueryData(
            PaymentAttemptReservation reservation,
            PayosQueryPaymentData data,
            String paymentLinkId,
            String storedPaymentLinkId,
            String status
    ) {
        boolean matches =
                Objects.equals(
                        data.orderCode(),
                        reservation.attemptId()
                )
                        && Objects.equals(
                        data.amount(),
                        reservation.totalAmount()
                )
                        && data.amountPaid() != null
                        && data.amountPaid() >= 0
                        && data.amountRemaining() != null
                        && data.amountRemaining() >= 0
                        && paymentLinkId != null
                        && paymentLinkId.length() <= 64
                        && status != null
                        && status.length() <= 20
                        && (storedPaymentLinkId == null
                        || Objects.equals(
                        storedPaymentLinkId,
                        paymentLinkId
                ));

        if (!matches) {
            throw invalidQueryResponse();
        }
    }

    private PayosPaymentQueryResult toQueryResult(
            PayosQueryPaymentData data
    ) {
        return new PayosPaymentQueryResult(
                data.id(),
                buildCheckoutUrl(data.id()),
                data.orderCode(),
                data.amount(),
                data.amountPaid(),
                data.amountRemaining(),
                data.status(),
                data.transactions(),
                data.cancellationReason(),
                data.canceledAt()
        );
    }

    private String buildCheckoutUrl(String paymentLinkId) {
        String checkoutBaseUrl =
                TextNormalizer.trimToNull(
                        properties.getCheckoutBaseUrl()
                );

        if (checkoutBaseUrl == null) {
            throw invalidQueryResponse();
        }

        while (checkoutBaseUrl.endsWith("/")) {
            checkoutBaseUrl = checkoutBaseUrl.substring(
                    0,
                    checkoutBaseUrl.length() - 1
            );
        }

        if (checkoutBaseUrl.isBlank()) {
            throw invalidQueryResponse();
        }

        try {
            return UriComponentsBuilder
                    .fromUriString(checkoutBaseUrl)
                    .pathSegment(paymentLinkId)
                    .build()
                    .encode()
                    .toUriString();
        } catch (IllegalArgumentException exception) {
            throw invalidQueryResponse();
        }
    }

    private PaymentProviderException invalidCreateResponse() {
        return new PaymentProviderException(
                "payOS returned an inconsistent create response",
                true
        );
    }

    private PaymentProviderException invalidQueryResponse() {
        return new PaymentProviderException(
                "payOS returned an invalid query response",
                true
        );
    }
}