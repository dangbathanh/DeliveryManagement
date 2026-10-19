package com.project.order_and_delivery_management.payment.internal.service.payos;

import com.project.order_and_delivery_management.payment.internal.config.PayosPaymentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SignatureService {

    private static final String HMAC_SHA_256 = "HmacSHA256";

    private final PayosPaymentProperties properties;
    private final ObjectMapper objectMapper;

    public String createPaymentRequestSignature(
            Long orderCode,
            Long amount,
            String description
    ) {
        String data = "amount=" + amount
                + "&cancelUrl=" + properties.getCancelUrl()
                + "&description=" + description
                + "&orderCode=" + orderCode
                + "&returnUrl=" + properties.getReturnUrl();

        return calculateSignature(data);
    }

    public boolean isValidWebhookSignature(
            Map<String, Object> data,
            String receivedSignature
    ) {
        return isValidPaymentDataSignature(
                data,
                receivedSignature
        );
    }

    public boolean isValidPaymentDataSignature(
            Map<String, Object> data,
            String receivedSignature
    ) {
        if (data == null
                || data.isEmpty()
                || receivedSignature == null
                || receivedSignature.isBlank()) {
            return false;
        }

        try {
            String canonicalData = data.entrySet()
                    .stream()
                    .sorted(Comparator.comparing(Map.Entry::getKey))
                    .map(entry ->
                            entry.getKey()
                                    + "="
                                    + canonicalValue(entry.getValue()))
                    .collect(Collectors.joining("&"));

            String expectedSignature =
                    calculateSignature(canonicalData);

            byte[] expectedBytes = expectedSignature.getBytes(
                    StandardCharsets.US_ASCII
            );

            byte[] receivedBytes = receivedSignature
                    .trim()
                    .toLowerCase(Locale.ROOT)
                    .getBytes(StandardCharsets.US_ASCII);

            return MessageDigest.isEqual(
                    expectedBytes,
                    receivedBytes
            );
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private String canonicalValue(Object value) {
        if (value == null) {
            return "";
        }

        if (value instanceof String
                || value instanceof Number
                || value instanceof Boolean) {
            return value.toString();
        }

        if (value instanceof Map<?, ?>
                || value instanceof List<?>) {
            try {
                return objectMapper.writeValueAsString(
                        canonicalJsonValue(value)
                );
            } catch (JacksonException exception) {
                throw new IllegalArgumentException(
                        "Unable to canonicalize payOS signature data",
                        exception
                );
            }
        }

        throw new IllegalArgumentException(
                "Unsupported payOS signature value type"
        );
    }

    private Object canonicalJsonValue(Object value) {
        if (value == null
                || value instanceof String
                || value instanceof Number
                || value instanceof Boolean) {
            return value;
        }

        if (value instanceof Map<?, ?> rawMap) {
            Map<String, Object> sortedMap = new TreeMap<>();

            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException(
                            "payOS signature map key must be a string"
                    );
                }

                sortedMap.put(
                        key,
                        canonicalJsonValue(entry.getValue())
                );
            }

            return sortedMap;
        }

        if (value instanceof List<?> rawList) {
            List<Object> values =
                    new ArrayList<>(rawList.size());

            for (Object item : rawList) {
                values.add(canonicalJsonValue(item));
            }

            return values;
        }

        throw new IllegalArgumentException(
                "Unsupported nested payOS signature value type"
        );
    }

    private String calculateSignature(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA_256);
            mac.init(new SecretKeySpec(
                    properties.getChecksumKey().getBytes(
                            StandardCharsets.UTF_8
                    ),
                    HMAC_SHA_256
            ));

            return HexFormat.of().formatHex(
                    mac.doFinal(data.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to calculate payOS signature",
                    exception
            );
        }
    }
}