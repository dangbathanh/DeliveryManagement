package com.project.order_and_delivery_management.payment.api.service;

import com.project.order_and_delivery_management.payment.api.dto.response.PaymentAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.ReceiverPaymentResponse;

public interface ReceiverPaymentService {

    PaymentAttemptResponse createPaymentAttempt(
            Long receiverCustomerId,
            Long orderId,
            String idempotencyKey
    );

    ReceiverPaymentResponse getPayment(
            Long receiverCustomerId,
            Long orderId
    );

}