package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.payment.internal.dto.request.PayosWebhookRequest;
import com.project.order_and_delivery_management.payment.internal.model.PayosVerifiedWebhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayosWebhookService {

    private final PayosWebhookTransactionalService
            transactionalService;

    private static final DateTimeFormatter
            TRANSACTION_TIME_FORMATTER =
            DateTimeFormatter.ofPattern(
                    "uuuu-MM-dd HH:mm:ss"
            );

    private static final ZoneId PAYOS_ZONE =
            ZoneId.of("Asia/Ho_Chi_Minh");

    private final PayosSignatureService signatureService;

    public PayosVerifiedWebhook verify(
            PayosWebhookRequest request
    ) {
        if (request == null
                || !signatureService.isValidWebhookSignature(
                request.data(),
                request.signature()
        )) {
             throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }

        Map<String, Object> data = request.data();

        try {
            return new PayosVerifiedWebhook(
                    requireLong(data, "orderCode"),
                    requireLong(data, "amount"),
                    requireString(data, "reference"),
                    parseTransactionTime(
                            requireString(
                                    data,
                                    "transactionDateTime"
                            )
                    ),
                    requireString(data, "currency"),
                    requireString(data, "paymentLinkId"),
                    requireString(data, "code"),
                    requireString(data, "desc")
            );
        } catch (RuntimeException exception) {
            if (exception instanceof BusinessException) {
                throw exception;
            }

            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }
    }

    private Long requireLong(
            Map<String, Object> data,
            String field
    ) {
        Object value = data.get(field);

        if (!(value instanceof Number)
                || !value.toString().matches("\\d+")) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }

        try {
            long parsed = Long.parseLong(value.toString());

            if (parsed <= 0) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        ErrorCode.PAYMENT_WEBHOOK_INVALID
                );
            }

            return parsed;
        } catch (NumberFormatException exception) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }
    }

    private String requireString(
            Map<String, Object> data,
            String field
    ) {
        Object value = data.get(field);

        if (!(value instanceof String rawValue)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }

        String normalized =
                TextNormalizer.trimToNull(rawValue);

        if (normalized == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }

        return normalized;
    }

    private Instant parseTransactionTime(
            String value
    ) {
        try {
            return LocalDateTime.parse(
                            value,
                            TRANSACTION_TIME_FORMATTER
                    )
                    .atZone(PAYOS_ZONE)
                    .toInstant();
        } catch (DateTimeException exception) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }
    }

    public void process(PayosWebhookRequest request) {
        PayosVerifiedWebhook webhook = verify(request);

        boolean routed =
                transactionalService.process(webhook);

        if (!routed) {
            log.info(
                    "Acknowledged signed payOS webhook"
                            + " without local Payment Attempt"
                            + " attemptId={}",
                    webhook.orderCode()
            );
        }
    }

}