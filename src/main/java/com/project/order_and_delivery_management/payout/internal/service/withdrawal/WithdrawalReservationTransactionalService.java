package com.project.order_and_delivery_management.payout.internal.service.withdrawal;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.payout.internal.config.WithdrawalProperties;
import com.project.order_and_delivery_management.payout.internal.entity.PayoutAccount;
import com.project.order_and_delivery_management.payout.internal.entity.Withdrawal;
import com.project.order_and_delivery_management.payout.internal.model.EncryptedPayoutValue;
import com.project.order_and_delivery_management.payout.internal.model.WithdrawalReservationResult;
import com.project.order_and_delivery_management.payout.internal.repository.PayoutAccountRepository;
import com.project.order_and_delivery_management.payout.internal.repository.WithdrawalRepository;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionContext;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionService;
import com.project.order_and_delivery_management.user.api.service.ShipperAccountStateQueryService;
import com.project.order_and_delivery_management.wallet.api.dto.request.WalletPostingCommand;
import com.project.order_and_delivery_management.wallet.api.service.ShipperWalletPostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
public class WithdrawalReservationTransactionalService {

    private static final String PROVIDER_REFERENCE_PREFIX =
            "WD-";

    private static final ZoneId BUSINESS_ZONE =
            ZoneId.of(BaseConstant.DEFAULT_TIMEZONE);

    private final WithdrawalRepository withdrawalRepository;
    private final PayoutAccountRepository accountRepository;
    private final WithdrawalProperties properties;
    private final PayoutEncryptionService encryptionService;
    private final ShipperAccountStateQueryService
            shipperAccountStateQueryService;
    private final ShipperWalletPostingService
            walletPostingService;

    @Transactional
    public WithdrawalReservationResult reserve(
            Long shipperId,
            Long amount,
            String rawIdempotencyKey
    ) {
        requireValidShipperId(shipperId);
        requireValidAmount(amount);

        String idempotencyKey =
                normalizeIdempotencyKey(rawIdempotencyKey);

        /*
         * Replay nhanh không yêu cầu account hiện còn ACTIVE hoặc
         * PayoutAccount hiện còn tồn tại.
         */
        Withdrawal existing = withdrawalRepository
                .findByShipperIdAndRequestIdempotencyKey(
                        shipperId,
                        idempotencyKey
                )
                .orElse(null);

        if (existing != null) {
            existing = withdrawalRepository
                    .findByIdForUpdate(existing.getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Existing Withdrawal was not found"
                    ));

            return replay(existing, amount);
        }

        requireActiveShipper(shipperId);

        /*
         * PUT/DELETE payout account và tạo Withdrawal được tuần tự hóa
         * trên cùng PayoutAccount.
         */
        PayoutAccount account = accountRepository
                .findActiveByShipperIdForUpdate(shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT,
                        ErrorCode
                                .WITHDRAWAL_PAYOUT_ACCOUNT_REQUIRED
                ));

        /*
         * Recheck sau khi đã lấy khóa PayoutAccount để xử lý hai POST
         * đồng thời dùng cùng Idempotency-Key.
         */
        existing = withdrawalRepository
                .findByShipperIdAndRequestIdempotencyKeyForUpdate(
                        shipperId,
                        idempotencyKey
                )
                .orElse(null);

        if (existing != null) {
            return replay(existing, amount);
        }

        if (withdrawalRepository
                .findOpenByShipperIdForUpdate(shipperId)
                .isPresent()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.WITHDRAWAL_IN_PROGRESS
            );
        }

        Instant reservedAt = Instant.now();

        requireWithinDailyLimits(
                shipperId,
                amount,
                reservedAt
        );

        String providerReference =
                PROVIDER_REFERENCE_PREFIX
                        + UUID.randomUUID();

        String accountNumber = encryptionService.decrypt(
                account.getAccountNumberCiphertext(),
                account.getAccountNumberKeyId(),
                PayoutEncryptionContext.forAccount(shipperId)
        );

        EncryptedPayoutValue encryptedSnapshot =
                encryptionService.encrypt(
                        accountNumber,
                        PayoutEncryptionContext.forWithdrawal(
                                providerReference
                        )
                );

        Withdrawal withdrawal = Withdrawal.reserve(
                shipperId,
                account.getId(),
                amount,
                BaseConstant.VND_CURRENCY,
                idempotencyKey,
                account.getBankBin(),
                encryptedSnapshot,
                account.getMaskedAccountNumber(),
                account.getProviderAccountName(),
                providerReference,
                reservedAt
        );

        withdrawal = withdrawalRepository.saveAndFlush(
                withdrawal
        );

        /*
         * Lock order:
         * PayoutAccount -> Withdrawal -> ShipperWallet.
         *
         * Wallet posting dùng Propagation.MANDATORY nên hold và
         * Withdrawal cùng commit hoặc cùng rollback.
         */
        walletPostingService.hold(
                new WalletPostingCommand(
                        shipperId,
                        WalletAccountType.EARNINGS,
                        amount,
                        BaseConstant.VND_CURRENCY,
                        BaseConstant
                                .WITHDRAWAL_HOLD_OPERATION_KEY_PREFIX
                                + withdrawal.getId(),
                        WalletReferenceType.WITHDRAWAL,
                        withdrawal.getId(),
                        reservedAt
                )
        );

        return toResult(withdrawal, false);
    }

    private WithdrawalReservationResult replay(
            Withdrawal withdrawal,
            Long requestedAmount
    ) {
        if (!withdrawal.matchesReplay(requestedAmount)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.WITHDRAWAL_REPLAY_MISMATCH
            );
        }

        return toResult(withdrawal, true);
    }

    private WithdrawalReservationResult toResult(
            Withdrawal withdrawal,
            boolean replayed
    ) {
        return new WithdrawalReservationResult(
                withdrawal.getId(),
                withdrawal.getShipperId(),
                withdrawal.getAmount(),
                withdrawal.getCurrency(),
                withdrawal.getStatus(),
                withdrawal.getProviderReference(),
                withdrawal.getReservedAt(),
                replayed
        );
    }

    private void requireWithinDailyLimits(
            Long shipperId,
            Long amount,
            Instant now
    ) {
        LocalDate businessDate = now
                .atZone(BUSINESS_ZONE)
                .toLocalDate();

        Instant from = businessDate
                .atStartOfDay(BUSINESS_ZONE)
                .toInstant();

        Instant to = businessDate
                .plusDays(1)
                .atStartOfDay(BUSINESS_ZONE)
                .toInstant();

        long dailyCount =
                withdrawalRepository.countCreatedWithin(
                        shipperId,
                        from,
                        to
                );

        if (dailyCount >= properties.getMaxDailyCount()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode
                            .WITHDRAWAL_DAILY_COUNT_LIMIT_REACHED
            );
        }

        long dailyAmount =
                withdrawalRepository.sumAmountCreatedWithin(
                        shipperId,
                        from,
                        to
                );

        if (dailyAmount < 0
                || dailyAmount
                > properties.getMaxDailyAmountVnd()
                - amount) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode
                            .WITHDRAWAL_DAILY_AMOUNT_LIMIT_REACHED
            );
        }
    }

    private void requireActiveShipper(Long shipperId) {
        if (!shipperAccountStateQueryService.isActive(
                shipperId
        )) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.WITHDRAWAL_SHIPPER_NOT_ACTIVE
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
                || amount < properties.getMinAmountVnd()
                || amount > properties.getMaxAmountVnd()) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.WITHDRAWAL_AMOUNT_OUT_OF_RANGE,
                    properties.getMinAmountVnd(),
                    properties.getMaxAmountVnd()
            );
        }
    }

    private String normalizeIdempotencyKey(String key) {
        String normalized = TextNormalizer.trimToNull(key);

        if (normalized == null
                || normalized.length()
                > BaseConstant
                .WITHDRAWAL_IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode
                            .WITHDRAWAL_IDEMPOTENCY_KEY_INVALID
            );
        }

        return normalized;
    }
}