package com.project.order_and_delivery_management.payout.internal.service.refund.impl;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.payout.api.dto.request.ReserveRefundDisbursementCommand;
import com.project.order_and_delivery_management.payout.api.service.RefundDisbursementReservationService;
import com.project.order_and_delivery_management.payout.internal.config.RefundProperties;
import com.project.order_and_delivery_management.payout.internal.entity.CustomerRefundAccount;
import com.project.order_and_delivery_management.payout.internal.entity.RefundDisbursement;
import com.project.order_and_delivery_management.payout.internal.model.EncryptedPayoutValue;
import com.project.order_and_delivery_management.payout.internal.repository.CustomerRefundAccountRepository;
import com.project.order_and_delivery_management.payout.internal.repository.RefundDisbursementRepository;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionContext;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class RefundDisbursementReservationServiceImpl
        implements RefundDisbursementReservationService {

    private static final String CURRENCY_VND = "VND";
    private static final String REFERENCE_PREFIX =
            "ORDER_REFUND_";

    private final CustomerRefundAccountRepository
            accountRepository;
    private final RefundDisbursementRepository
            disbursementRepository;
    private final PayoutEncryptionService encryptionService;
    private final RefundProperties refundProperties;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserve(
            ReserveRefundDisbursementCommand command
    ) {
        validateCommand(command);

        RefundDisbursement existing =
                disbursementRepository
                        .findByRefundIdForUpdate(
                                command.refundId()
                        )
                        .orElse(null);

        if (existing != null) {
            requireMatchingReplay(existing, command);
            return;
        }

        CustomerRefundAccount account = accountRepository
                .findActiveByCustomerIdForUpdate(
                        command.recipientCustomerId()
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT,
                        ErrorCode.REFUND_ACCOUNT_REQUIRED
                ));

        String providerReference =
                REFERENCE_PREFIX + command.refundId();

        String accountNumber = encryptionService.decrypt(
                account.getAccountNumberCiphertext(),
                account.getAccountNumberKeyId(),
                PayoutEncryptionContext
                        .forCustomerRefundAccount(
                                command.recipientCustomerId()
                        )
        );

        EncryptedPayoutValue encryptedSnapshot =
                encryptionService.encrypt(
                        accountNumber,
                        PayoutEncryptionContext
                                .forRefundDisbursement(
                                        providerReference
                                )
                );

        RefundDisbursement disbursement =
                RefundDisbursement.reserve(
                        command.refundId(),
                        account.getId(),
                        command.recipientCustomerId(),
                        command.amount(),
                        command.currency(),
                        account.getBankBin(),
                        encryptedSnapshot,
                        account.getMaskedAccountNumber(),
                        account.getProviderAccountName(),
                        refundProperties.getProvider(),
                        providerReference,
                        providerReference,
                        command.reservedAt()
                );

        disbursementRepository.saveAndFlush(disbursement);

        log.info(
                "Refund disbursement reserved"
                        + " refundId={} disbursementId={}"
                        + " recipientCustomerId={} provider={}",
                command.refundId(),
                disbursement.getId(),
                command.recipientCustomerId(),
                disbursement.getProvider()
        );
    }

    private void requireMatchingReplay(
            RefundDisbursement existing,
            ReserveRefundDisbursementCommand command
    ) {
        if (!existing.matchesReservation(
                command.recipientCustomerId(),
                command.amount(),
                command.currency()
        )) {
            throw new IllegalStateException(
                    "Refund disbursement reservation"
                            + " replay does not match"
            );
        }
    }

    private void validateCommand(
            ReserveRefundDisbursementCommand command
    ) {
        boolean valid = command != null
                && command.refundId() != null
                && command.refundId() > 0
                && command.recipientCustomerId() != null
                && command.recipientCustomerId() > 0
                && command.amount() != null
                && command.amount() > 0
                && CURRENCY_VND.equals(command.currency())
                && command.reservedAt() != null;

        if (!valid) {
            throw new IllegalArgumentException(
                    "Refund disbursement command is invalid"
            );
        }
    }
}