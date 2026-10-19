package com.project.order_and_delivery_management.payment.internal.service.payos;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;
import com.project.order_and_delivery_management.core.constant.WalletTopUpStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.entity.WalletTopUp;
import com.project.order_and_delivery_management.payment.internal.model.PayosVerifiedWebhook;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRoutingProjection;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import com.project.order_and_delivery_management.payment.internal.repository.WalletTopUpRepository;
import com.project.order_and_delivery_management.wallet.api.dto.request.WalletPostingCommand;
import com.project.order_and_delivery_management.wallet.api.service.ShipperWalletPostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class WebhookTransactionalService {

    private static final String SUCCESS_CODE = "00";

    private final OnlinePaymentOrderService orderService;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final WalletTopUpRepository topUpRepository;
    private final ShipperWalletPostingService walletPostingService;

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

        if (isShippingFeeRouting(routing)) {
            processShippingFee(
                    routing,
                    webhook
            );
            return true;
        }

        if (isWalletTopUpRouting(routing)) {
            processWalletTopUp(
                    routing,
                    webhook
            );
            return true;
        }

        throw new IllegalStateException(
                "Webhook Payment Attempt routing is invalid"
        );
    }

    private void processShippingFee(
            PaymentAttemptRoutingProjection routing,
            PayosVerifiedWebhook webhook
    ) {
        /*
         * Lock order:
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

        validateShippingFeeStoredState(
                routing,
                order,
                payment,
                attempt
        );

        validateWebhook(
                webhook,
                payment.getShippingFeeAmount(),
                payment.getCurrency(),
                attempt
        );

        if (attempt.getStatus()
                == PaymentAttemptStatus.SUCCEEDED) {
            validateDuplicateShippingFeeWebhook(
                    webhook,
                    payment,
                    attempt
            );
            return;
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
    }

    private void processWalletTopUp(
            PaymentAttemptRoutingProjection routing,
            PayosVerifiedWebhook webhook
    ) {
        /*
         * Lock order:
         * WalletTopUp -> PaymentAttempt -> ShipperWallet.
         */
        WalletTopUp topUp = topUpRepository
                .findByIdForUpdate(routing.getWalletTopUpId())
                .orElseThrow(() -> new IllegalStateException(
                        "Webhook Wallet top-up does not exist"
                ));

        PaymentAttempt attempt = attemptRepository
                .findAttemptForUpdate(routing.getAttemptId())
                .orElseThrow(() -> new IllegalStateException(
                        "Webhook Wallet top-up attempt does not exist"
                ));

        validateWalletTopUpStoredState(
                routing,
                topUp,
                attempt
        );

        validateWebhook(
                webhook,
                topUp.getAmount(),
                topUp.getCurrency(),
                attempt
        );

        if (attempt.getStatus()
                == PaymentAttemptStatus.SUCCEEDED) {
            validateDuplicateWalletTopUpWebhook(
                    webhook,
                    topUp,
                    attempt
            );
            return;
        }

        attempt.markSucceeded(
                webhook.reference(),
                webhook.resultCode(),
                webhook.transactionTime()
        );

        boolean firstSuccessfulTopUp =
                topUp.markPaid(webhook.transactionTime());

        if (!firstSuccessfulTopUp) {
            throw new IllegalStateException(
                    "Wallet top-up was paid by another attempt"
            );
        }

        walletPostingService.creditAvailable(
                new WalletPostingCommand(
                        topUp.getShipperId(),
                        WalletAccountType.OPERATING,
                        topUp.getAmount(),
                        topUp.getCurrency(),
                        walletTopUpOperationKey(
                                topUp.getId()
                        ),
                        WalletReferenceType.WALLET_TOP_UP,
                        topUp.getId(),
                        webhook.transactionTime()
                )
        );
    }

    private boolean isShippingFeeRouting(
            PaymentAttemptRoutingProjection routing
    ) {
        return routing.getOrderId() != null
                && routing.getPaymentId() != null
                && routing.getWalletTopUpId() == null;
    }

    private boolean isWalletTopUpRouting(
            PaymentAttemptRoutingProjection routing
    ) {
        return routing.getOrderId() == null
                && routing.getPaymentId() == null
                && routing.getWalletTopUpId() != null;
    }

    private void validateShippingFeeStoredState(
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
                        && attempt.getWalletTopUpId() == null
                        && Objects.equals(
                        payment.getPayerCustomerId(),
                        order.payerCustomerId()
                )
                        && Objects.equals(
                        payment.getShippingFeeAmount(),
                        order.shippingFeeAmount()
                )
                        && Objects.equals(
                        payment.getCurrency(),
                        order.currency()
                );

        if (!matches) {
            throw new IllegalStateException(
                    "Webhook routing does not match Payment state"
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

    private void validateWalletTopUpStoredState(
            PaymentAttemptRoutingProjection routing,
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
        boolean matches =
                Objects.equals(
                        routing.getWalletTopUpId(),
                        topUp.getId()
                )
                        && Objects.equals(
                        routing.getAttemptId(),
                        attempt.getId()
                )
                        && attempt.getPaymentId() == null
                        && Objects.equals(
                        attempt.getWalletTopUpId(),
                        topUp.getId()
                )
                        && attempt.getProvider()
                        == PaymentProvider.PAYOS
                        && BaseConstant.VND_CURRENCY.equals(
                        topUp.getCurrency()
                )
                        && topUp.getAmount() != null
                        && topUp.getAmount() > 0
                        && (topUp.getStatus()
                        == WalletTopUpStatus.PENDING
                        || topUp.getStatus()
                        == WalletTopUpStatus.PAID);

        if (!matches) {
            throw new IllegalStateException(
                    "Webhook routing does not match Wallet top-up state"
            );
        }
    }

    private void validateWebhook(
            PayosVerifiedWebhook webhook,
            Long expectedAmount,
            String expectedCurrency,
            PaymentAttempt attempt
    ) {
        boolean matches =
                Objects.equals(
                        webhook.orderCode(),
                        attempt.getId()
                ) && Objects.equals(
                        webhook.paymentLinkId(),
                        attempt.getProviderPaymentLinkId()
                ) && Objects.equals(
                        webhook.amount(),
                        expectedAmount
                ) && BaseConstant.VND_CURRENCY.equals(
                        webhook.currency()
                ) && BaseConstant.VND_CURRENCY.equals(
                        expectedCurrency
                ) && SUCCESS_CODE.equals(
                        webhook.resultCode()
                ) && webhook.paymentLinkId() != null && webhook.paymentLinkId().length() <= 64 && webhook.reference() != null && webhook.reference().length() <= 100;

        if (!matches) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.PAYMENT_WEBHOOK_INVALID
            );
        }
    }

    private void validateDuplicateShippingFeeWebhook(
            PayosVerifiedWebhook webhook,
            Payment payment,
            PaymentAttempt attempt
    ) {
        boolean matches =
                payment.getStatus() == PaymentStatus.PAID
                        && Objects.equals(
                        attempt.getProviderTransactionId(),
                        webhook.reference()
                );

        if (!matches) {
            throw new IllegalStateException(
                    "Duplicate webhook conflicts with Payment state"
            );
        }
    }

    private void validateDuplicateWalletTopUpWebhook(
            PayosVerifiedWebhook webhook,
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
        boolean matches =
                topUp.getStatus() == WalletTopUpStatus.PAID
                        && Objects.equals(
                        attempt.getProviderTransactionId(),
                        webhook.reference()
                )
                        && Objects.equals(
                        topUp.getPaidAt(),
                        webhook.transactionTime()
                );

        if (!matches) {
            throw new IllegalStateException(
                    "Duplicate webhook conflicts with Wallet top-up state"
            );
        }
    }

    private String walletTopUpOperationKey(Long topUpId) {
        return BaseConstant.WALLET_TOP_UP_OPERATION_KEY_PREFIX
                + topUpId;
    }
}