package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.model.PayosVerifiedWebhook;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRoutingProjection;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PayosWebhookTransactionalService {

    private static final String SUCCESS_CODE = "00";

    private final OnlinePaymentOrderService orderService;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;

    @Transactional
    public boolean process(PayosVerifiedWebhook webhook) {
        PaymentAttemptRoutingProjection routing =
                attemptRepository
                        .findRoutingByAttemptId(
                                webhook.orderCode()
                        )
                        .orElse(null);

        if (routing == null) {
            return false;
        }

        /*
         * Lock bắt buộc theo thứ tự:
         * Order -> Payment -> PaymentAttempt.
         */
        OnlinePaymentOrderSnapshot order =
                orderService.lockForPaymentProcessing(
                        routing.getOrderId()
                );

        Payment payment = paymentRepository
                .findPaymentForUpdate(routing.getPaymentId())
                .orElseThrow(() -> new IllegalStateException(
                        "Webhook Payment does not exist"
                ));

        PaymentAttempt attempt = attemptRepository
                .findAttemptForUpdate(routing.getAttemptId())
                .orElseThrow(() -> new IllegalStateException(
                        "Webhook Payment Attempt does not exist"
                ));

        validateStoredState(
                routing,
                order,
                payment,
                attempt
        );

        validateWebhook(
                webhook,
                payment,
                attempt
        );

        if (attempt.getStatus()
                == PaymentAttemptStatus.SUCCEEDED) {
            validateDuplicateWebhook(
                    webhook,
                    payment,
                    attempt
            );
            return true;
        }

        attempt.markSucceeded(
                webhook.reference(),
                webhook.resultCode(),
                webhook.transactionTime()
        );

        boolean firstSuccessfulPayment =
                payment.markPaid(webhook.transactionTime());

        if (firstSuccessfulPayment) {
            orderService.confirmOnlinePayment(
                    order.orderId()
            );
        }

        return true;
    }

    private void validateStoredState(
            PaymentAttemptRoutingProjection routing,
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt
    ) {
        boolean matches =
                Objects.equals(
                        routing.getOrderId(),
                        order.orderId()
                )
                        && Objects.equals(
                        routing.getPaymentId(),
                        payment.getId()
                )
                        && Objects.equals(
                        routing.getAttemptId(),
                        attempt.getId()
                )
                        && Objects.equals(
                        payment.getOrderId(),
                        order.orderId()
                )
                        && Objects.equals(
                        attempt.getPaymentId(),
                        payment.getId()
                )
                        && Objects.equals(
                        payment.getOwnerCustomerId(),
                        order.ownerCustomerId()
                )
                        && Objects.equals(
                        payment.getPayerCustomerId(),
                        order.receiverCustomerId()
                )
                        && Objects.equals(
                        payment.getGoodsAmount(),
                        order.goodsAmount()
                )
                        && Objects.equals(
                        payment.getShippingAmount(),
                        order.shippingAmount()
                )
                        && Objects.equals(
                        payment.getTotalAmount(),
                        order.totalAmount()
                )
                        && Objects.equals(
                        payment.getCurrency(),
                        order.currency()
                );

        if (!matches) {
            throw new IllegalStateException(
                    "Webhook routing does not match stored state"
            );
        }

        if (attempt.getProvider() != PaymentProvider.PAYOS) {
            throw new IllegalStateException(
                    "Webhook Payment Attempt provider is invalid"
            );
        }

        if (payment.getStatus() != PaymentStatus.PENDING
                && payment.getStatus() != PaymentStatus.PAID) {
            throw new IllegalStateException(
                    "Webhook Payment status is invalid"
            );
        }
    }

    private void validateWebhook(
            PayosVerifiedWebhook webhook,
            Payment payment,
            PaymentAttempt attempt
    ) {
        boolean matches =
                Objects.equals(
                        webhook.orderCode(),
                        attempt.getId()
                )
                        && Objects.equals(
                        webhook.paymentLinkId(),
                        attempt.getProviderPaymentLinkId()
                )
                        && Objects.equals(
                        webhook.amount(),
                        payment.getTotalAmount()
                )
                        && BaseConstant.VND_CURRENCY.equals(
                        webhook.currency()
                )
                        && BaseConstant.VND_CURRENCY.equals(
                        payment.getCurrency()
                )
                        && SUCCESS_CODE.equals(
                        webhook.resultCode()
                )
                        && webhook.paymentLinkId().length() <= 64
                        && webhook.reference().length() <= 100
                        && webhook.resultCode().length() <= 20;

        if (!matches) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }
    }

    private void validateDuplicateWebhook(
            PayosVerifiedWebhook webhook,
            Payment payment,
            PaymentAttempt attempt
    ) {
        boolean duplicateMatches =
                payment.getStatus() == PaymentStatus.PAID
                        && Objects.equals(
                        attempt.getProviderTransactionId(),
                        webhook.reference()
                );

        if (!duplicateMatches) {
            throw new IllegalStateException(
                    "Duplicate webhook conflicts with stored state"
            );
        }
    }


}