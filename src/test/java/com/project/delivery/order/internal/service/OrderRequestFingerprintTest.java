package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.request.OrderAddressRequest;
import com.project.delivery.order.api.dto.request.OrderGoodsRequest;
import com.project.delivery.order.api.dto.request.OrderShippingFeeRequest;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class OrderRequestFingerprintTest {

    private final OrderRequestFingerprint fingerprint =
            new OrderRequestFingerprint(JsonMapper.builder().build());

    @Test
    void sameRequestProducesSameSha256Hex() {
        String first = fingerprint.hash(request("Giao giờ hành chính"));
        String second = fingerprint.hash(request("Giao giờ hành chính"));

        assertEquals(first, second);
        assertEquals(64, first.length());
        assertTrue(first.matches("[0-9a-f]{64}"), first);
    }

    @Test
    void anyChangedFieldProducesDifferentHash() {
        assertNotEquals(
                fingerprint.hash(request("Giao giờ hành chính")),
                fingerprint.hash(request("Giao buổi tối"))
        );
        assertNotEquals(
                fingerprint.hash(request(null)),
                fingerprint.hash(request(""))
        );
    }

    private static CreateCustomerOrderRequest request(String notes) {
        return new CreateCustomerOrderRequest(
                DeliveryServiceType.MOTORBIKE,
                new OrderAddressRequest(
                        "Sender",
                        "0900000001",
                        "1 Le Loi",
                        new BigDecimal("10.77689000"),
                        new BigDecimal("106.70081000")
                ),
                new OrderAddressRequest(
                        "Receiver",
                        "0900000002",
                        "2 Nguyen Hue",
                        new BigDecimal("10.77400000"),
                        new BigDecimal("106.70380000")
                ),
                new OrderGoodsRequest(GoodsType.STANDARD, GoodsWeightTier.UP_TO_2_KG, 0L, null),
                0L,
                new OrderShippingFeeRequest(ShippingFeePayer.SENDER, ShippingFeePaymentMethod.CASH),
                null,
                notes
        );
    }
}
