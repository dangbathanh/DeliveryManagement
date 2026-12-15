package com.project.delivery.order.internal.service;

import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
@RequiredArgsConstructor
public class OrderRequestFingerprint {

    private final ObjectMapper objectMapper;

    public String hash(CreateCustomerOrderRequest request) {
        try {
            byte[] digest = MessageDigest
                    .getInstance("SHA-256")
                    .digest(objectMapper.writeValueAsBytes(request));

            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is not available",
                    exception
            );
        }
    }
}
