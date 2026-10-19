package com.project.order_and_delivery_management.payment.internal.service.wallettopup;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.WalletTopUpStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.payment.internal.config.PayosPaymentProperties;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.entity.WalletTopUp;
import com.project.order_and_delivery_management.payment.internal.mapper.WalletTopUpMapper;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.WalletTopUpRepository;
import com.project.order_and_delivery_management.user.api.service.ShipperAccountStateQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service("walletTopUpAttemptReservationTransactionalService")
@RequiredArgsConstructor
public class AttemptReservationTransactionalService {

    private final PayosPaymentProperties payosProperties;
    private final ShipperAccountStateQueryService
            shipperAccountStateQueryService;
    private final WalletTopUpRepository topUpRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final WalletTopUpMapper walletTopUpMapper;

    @Transactional
    public WalletTopUpAttemptReservation reserve(
            Long shipperId,
            Long amount,
            String idempotencyKey
    ) {
        requireValidShipperId(shipperId);
        requireValidAmount(amount);

        String normalizedKey =
                normalizeIdempotencyKey(idempotencyKey);

        WalletTopUp existing = topUpRepository
                .findByShipperIdAndRequestIdempotencyKey(
                        shipperId,
                        normalizedKey
                )
                .orElse(null);

        if (existing != null) {
            return lockAndReplay(
                    shipperId,
                    amount,
                    normalizedKey
            );
        }

        requireActiveShipper(shipperId);

        existing = topUpRepository
                .findByShipperIdAndRequestIdempotencyKeyForUpdate(
                        shipperId,
                        normalizedKey
                )
                .orElse(null);

        if (existing != null) {
            return replay(existing, amount);
        }

        WalletTopUp topUp = WalletTopUp.builder()
                .shipperId(shipperId)
                .status(WalletTopUpStatus.PENDING)
                .amount(amount)
                .currency(BaseConstant.VND_CURRENCY)
                .requestIdempotencyKey(normalizedKey)
                .build();

        topUp = topUpRepository.saveAndFlush(topUp);

        PaymentAttempt attempt = PaymentAttempt.builder()
                .paymentId(null)
                .walletTopUpId(topUp.getId())
                .provider(PaymentProvider.PAYOS)
                .status(PaymentAttemptStatus.CREATED)
                .idempotencyKey(normalizedKey)
                .expiresAt(
                        Instant.now().plus(
                                payosProperties.getCheckoutTtl()
                        )
                )
                .build();

        attempt = attemptRepository.saveAndFlush(attempt);

        return validateAndMapReservation(
                topUp,
                attempt,
                false
        );
    }

    private WalletTopUpAttemptReservation lockAndReplay(
            Long shipperId,
            Long amount,
            String idempotencyKey
    ) {
        WalletTopUp topUp = topUpRepository
                .findByShipperIdAndRequestIdempotencyKeyForUpdate(
                        shipperId,
                        idempotencyKey
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Wallet top-up disappeared during replay"
                ));

        return replay(topUp, amount);
    }

    private WalletTopUpAttemptReservation replay(
            WalletTopUp topUp,
            Long requestedAmount
    ) {
        if (!Objects.equals(
                topUp.getAmount(),
                requestedAmount
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.SHIPPER_WALLET_TOP_UP_REPLAY_MISMATCH
            );
        }

        PaymentAttempt attempt = attemptRepository
                .findFirstByWalletTopUpIdOrderByIdDesc(
                        topUp.getId()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Wallet top-up has no Payment Attempt"
                ));

        return validateAndMapReservation(
                topUp,
                attempt,
                true
        );
    }

    private WalletTopUpAttemptReservation
    validateAndMapReservation(
            WalletTopUp topUp,
            PaymentAttempt attempt,
            boolean reused
    ) {
        validateStoredState(topUp, attempt);

        return walletTopUpMapper.toAttemptReservation(
                topUp,
                attempt,
                reused
        );
    }

    private void validateStoredState(
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
        boolean valid =
                topUp.getId() != null
                        && topUp.getShipperId() != null
                        && topUp.getShipperId() > 0
                        && topUp.getAmount() != null
                        && topUp.getAmount() > 0
                        && BaseConstant.VND_CURRENCY.equals(
                        topUp.getCurrency()
                )
                        && topUp.getStatus() != null
                        && attempt.getId() != null
                        && attempt.getPaymentId() == null
                        && Objects.equals(
                        attempt.getWalletTopUpId(),
                        topUp.getId()
                )
                        && attempt.getProvider()
                        == PaymentProvider.PAYOS
                        && attempt.getStatus() != null
                        && attempt.getExpiresAt() != null;

        if (!valid) {
            throw new IllegalStateException(
                    "Stored Wallet top-up reservation is invalid"
            );
        }
    }

    private void requireActiveShipper(Long shipperId) {
        if (!shipperAccountStateQueryService.isActive(shipperId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode
                            .SHIPPER_WALLET_TOP_UP_ACCOUNT_NOT_ACTIVE
            );
        }
    }

    private void requireValidShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }

    private void requireValidAmount(Long amount) {
        if (amount == null
                || amount < BaseConstant.WALLET_TOP_UP_MIN_AMOUNT_VND
                || amount > BaseConstant.WALLET_TOP_UP_MAX_AMOUNT_VND) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode
                            .SHIPPER_WALLET_TOP_UP_AMOUNT_OUT_OF_RANGE,
                    BaseConstant.WALLET_TOP_UP_MIN_AMOUNT_VND,
                    BaseConstant.WALLET_TOP_UP_MAX_AMOUNT_VND
            );
        }
    }

    private String normalizeIdempotencyKey(String key) {
        String normalized = TextNormalizer.trimToNull(key);

        if (normalized == null
                || normalized.length()
                > BaseConstant.PAYMENT_IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode
                            .SHIPPER_WALLET_TOP_UP_IDEMPOTENCY_KEY_INVALID
            );
        }

        return normalized;
    }
}