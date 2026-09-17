package com.project.order_and_delivery_management.payment.api.service;

import com.project.order_and_delivery_management.payment.api.dto.response.PaymentAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.ShippingFeePaymentResponse;

public interface CustomerShippingFeePaymentService {

    PaymentAttemptResponse createPaymentAttempt(
            Long ownerCustomerId,
            Long orderId,
            String idempotencyKey
    );

    ShippingFeePaymentResponse getPayment(
            Long ownerCustomerId,
            Long orderId
    );
}