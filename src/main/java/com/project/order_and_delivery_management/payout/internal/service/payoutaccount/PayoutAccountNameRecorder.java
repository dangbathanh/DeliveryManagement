package com.project.order_and_delivery_management.payout.internal.service.payoutaccount;

import com.project.order_and_delivery_management.payout.internal.entity.PayoutAccount;
import com.project.order_and_delivery_management.payout.internal.entity.Withdrawal;
import com.project.order_and_delivery_management.payout.internal.repository.PayoutAccountRepository;
import com.project.order_and_delivery_management.payout.internal.repository.WithdrawalRepository;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionContext;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
public class PayoutAccountNameRecorder {

    private final WithdrawalRepository withdrawalRepository;
    private final PayoutAccountRepository accountRepository;
    private final PayoutEncryptionService encryptionService;

    @Transactional
    public void recordIfCurrent(
            Long withdrawalId,
            String providerAccountName
    ) {
        if (withdrawalId == null || withdrawalId <= 0) {
            throw new IllegalArgumentException(
                    "Withdrawal ID must be greater than zero"
            );
        }

        String normalizedName =
                normalize(providerAccountName);

        if (normalizedName == null) {
            return;
        }

        Withdrawal withdrawal = withdrawalRepository
                .findById(withdrawalId)
                .orElse(null);

        if (withdrawal == null) {
            return;
        }

        /*
         * Khóa account để PUT /payout-account không thể thay đổi
         * tài khoản trong lúc đang so sánh và ghi tên.
         */
        PayoutAccount currentAccount = accountRepository
                .findByShipperIdForUpdate(
                        withdrawal.getShipperId()
                )
                .orElse(null);

        if (currentAccount == null
                || !currentAccount.isActive()) {
            return;
        }

        if (!Objects.equals(
                currentAccount.getId(),
                withdrawal.getPayoutAccountId()
        )) {
            return;
        }

        if (!Objects.equals(
                currentAccount.getBankBin(),
                withdrawal.getDestinationBankBin()
        )) {
            return;
        }

        String currentAccountNumber =
                encryptionService.decrypt(
                        currentAccount
                                .getAccountNumberCiphertext(),
                        currentAccount
                                .getAccountNumberKeyId(),
                        PayoutEncryptionContext.forAccount(
                                withdrawal.getShipperId()
                        )
                );

        String withdrawalAccountNumber =
                encryptionService.decrypt(
                        withdrawal
                                .getDestinationAccountNumberCiphertext(),
                        withdrawal
                                .getDestinationAccountNumberKeyId(),
                        PayoutEncryptionContext.forWithdrawal(
                                withdrawal.getProviderReference()
                        )
                );

        if (!secureEquals(
                currentAccountNumber,
                withdrawalAccountNumber
        )) {
            return;
        }

        if (Objects.equals(
                currentAccount.getProviderAccountName(),
                normalizedName
        )) {
            return;
        }

        currentAccount.recordProviderAccountName(
                normalizedName
        );

        log.info(
                "Provider payout account name recorded"
                        + " withdrawalId={} payoutAccountId={}",
                withdrawalId,
                currentAccount.getId()
        );
    }

    private boolean secureEquals(
            String first,
            String second
    ) {
        if (first == null || second == null) {
            return false;
        }

        return MessageDigest.isEqual(
                first.getBytes(StandardCharsets.UTF_8),
                second.getBytes(StandardCharsets.UTF_8)
        );
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}