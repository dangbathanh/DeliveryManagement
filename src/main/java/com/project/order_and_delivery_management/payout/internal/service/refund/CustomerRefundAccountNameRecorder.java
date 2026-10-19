package com.project.order_and_delivery_management.payout.internal.service.refundaccount;

import com.project.order_and_delivery_management.core.constant.RefundProvider;
import com.project.order_and_delivery_management.payout.internal.entity.CustomerRefundAccount;
import com.project.order_and_delivery_management.payout.internal.entity.RefundDisbursement;
import com.project.order_and_delivery_management.payout.internal.repository.CustomerRefundAccountRepository;
import com.project.order_and_delivery_management.payout.internal.repository.RefundDisbursementRepository;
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
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class CustomerRefundAccountNameRecorder {

    private final RefundDisbursementRepository
            disbursementRepository;
    private final CustomerRefundAccountRepository
            accountRepository;
    private final PayoutEncryptionService encryptionService;

    @Transactional
    public void recordIfCurrent(
            Long disbursementId,
            String providerAccountName
    ) {
        if (disbursementId == null
                || disbursementId <= 0) {
            throw new IllegalArgumentException(
                    "Disbursement ID must be greater than zero"
            );
        }

        String normalizedName =
                normalize(providerAccountName);

        if (normalizedName == null) {
            return;
        }

        RefundDisbursement disbursement =
                disbursementRepository
                        .findById(disbursementId)
                        .orElse(null);

        if (disbursement == null
                || disbursement.getProvider()
                != RefundProvider.PAYOS_PAYOUT) {
            return;
        }

        /*
         * Khóa account để PUT /customer/refund-account
         * không thể thay đổi tài khoản trong lúc so sánh.
         */
        CustomerRefundAccount currentAccount =
                accountRepository
                        .findByCustomerIdForUpdate(
                                disbursement
                                        .getRecipientCustomerId()
                        )
                        .orElse(null);

        if (currentAccount == null
                || !currentAccount.isActive()) {
            return;
        }

        if (!Objects.equals(
                currentAccount.getId(),
                disbursement.getRefundAccountId()
        )) {
            return;
        }

        if (!Objects.equals(
                currentAccount.getBankBin(),
                disbursement.getDestinationBankBin()
        )) {
            return;
        }

        String currentAccountNumber =
                encryptionService.decrypt(
                        currentAccount
                                .getAccountNumberCiphertext(),
                        currentAccount
                                .getAccountNumberKeyId(),
                        PayoutEncryptionContext
                                .forCustomerRefundAccount(
                                        currentAccount
                                                .getCustomerId()
                                )
                );

        String snapshotAccountNumber =
                encryptionService.decrypt(
                        disbursement
                                .getDestinationAccountNumberCiphertext(),
                        disbursement
                                .getDestinationAccountNumberKeyId(),
                        PayoutEncryptionContext
                                .forRefundDisbursement(
                                        disbursement
                                                .getProviderReference()
                                )
                );

        if (!secureEquals(
                currentAccountNumber,
                snapshotAccountNumber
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
                "Customer refund account name recorded"
                        + " disbursementId={}"
                        + " refundAccountId={}",
                disbursementId,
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

        return normalized.isEmpty()
                ? null
                : normalized;
    }
}