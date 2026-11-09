package com.project.delivery.payment.api.service;

import com.project.delivery.payment.api.dto.response.PaymentAttemptResponse;
import com.project.delivery.payment.api.dto.response.ShippingFeePaymentResponse;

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