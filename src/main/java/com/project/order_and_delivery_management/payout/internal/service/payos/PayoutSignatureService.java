package com.project.order_and_delivery_management.payout.internal.service.payos;

import com.project.order_and_delivery_management.payout.internal.config.PayosPayoutProperties;
import com.project.order_and_delivery_management.payout.internal.dto.request.PayosCreatePayoutRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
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
public class PayoutSignatureService {

    private static final String HMAC_SHA_256 =
            "HmacSHA256";

    private final PayosPayoutProperties properties;

    public String createSignature(
            PayosCreatePayoutRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "payOS payout request is required"
            );
        }

        Map<String, String> values = new TreeMap<>();
        values.put("referenceId", request.getReferenceId());
        values.put(
                "amount",
                String.valueOf(request.getAmount())
        );
        values.put(
                "description",
                request.getDescription()
        );
        values.put("toBin", request.getToBin());
        values.put(
                "toAccountNumber",
                request.getToAccountNumber()
        );

        String canonicalData = values.entrySet()
                .stream()
                .map(entry ->
                        encode(entry.getKey())
                                + "="
                                + encodeNullable(
                                entry.getValue()
                        )
                )
                .collect(Collectors.joining("&"));

        return calculateHmac(canonicalData);
    }

    private String encodeNullable(String value) {
        return encode(value == null ? "" : value);
    }

    private String encode(String value) {
        return URLEncoder
                .encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20");
    }

    private String calculateHmac(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA_256);

            mac.init(new SecretKeySpec(
                    properties.getChecksumKey().getBytes(
                            StandardCharsets.UTF_8
                    ),
                    HMAC_SHA_256
            ));

            return HexFormat.of().formatHex(
                    mac.doFinal(
                            data.getBytes(StandardCharsets.UTF_8)
                    )
            );
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to calculate payOS payout signature",
                    exception
            );
        }
    }
}