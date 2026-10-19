package com.project.order_and_delivery_management.payout.internal.service.payoutaccount.impl;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.payout.api.dto.request.UpdatePayoutAccountRequest;
import com.project.order_and_delivery_management.payout.api.dto.response.PayoutAccountResponse;
import com.project.order_and_delivery_management.payout.api.service.ShipperPayoutAccountService;
import com.project.order_and_delivery_management.payout.internal.entity.PayoutAccount;
import com.project.order_and_delivery_management.payout.internal.mapper.PayoutAccountMapper;
import com.project.order_and_delivery_management.payout.internal.model.EncryptedPayoutValue;
import com.project.order_and_delivery_management.payout.internal.repository.PayoutAccountRepository;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionContext;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionService;
import com.project.order_and_delivery_management.user.api.service.ShipperAccountStateQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
public class ShipperPayoutAccountServiceImpl
        implements ShipperPayoutAccountService {

    private static final int MASKED_SUFFIX_LENGTH = 4;

    private final PayoutAccountRepository accountRepository;
    private final PayoutAccountMapper accountMapper;
    private final PayoutEncryptionService encryptionService;
    private final ShipperAccountStateQueryService
            shipperAccountStateQueryService;

    @Override
    @Transactional(readOnly = true)
    public PayoutAccountResponse getAccount(Long shipperId) {
        requireValidShipperId(shipperId);

        PayoutAccount account = accountRepository
                .findActiveByShipperId(shipperId)
                .orElseThrow(this::accountNotFound);

        return accountMapper.toResponse(account);
    }

    @Override
    @Transactional
    public PayoutAccountResponse replaceAccount(
            Long shipperId,
            UpdatePayoutAccountRequest request
    ) {
        requireValidShipperId(shipperId);
        requireRequest(request);
        requireActiveShipper(shipperId);

        String bankBin = request.bankBin().trim();
        String accountNumber =
                request.accountNumber().trim();

        EncryptedPayoutValue encryptedAccountNumber =
                encryptionService.encrypt(
                        accountNumber,
                        PayoutEncryptionContext.forAccount(shipperId)
                );

        String maskedAccountNumber =
                maskAccountNumber(accountNumber);

        PayoutAccount account = accountRepository
                .findByShipperIdForUpdate(shipperId)
                .orElse(null);

        if (account == null) {
            account = PayoutAccount.create(
                    shipperId,
                    bankBin,
                    encryptedAccountNumber,
                    maskedAccountNumber
            );
        } else {
            account.replace(
                    bankBin,
                    encryptedAccountNumber,
                    maskedAccountNumber
            );
        }

        account = accountRepository.saveAndFlush(account);

        log.info(
                "Shipper payout account replaced"
                        + " shipperId={} payoutAccountId={}",
                shipperId,
                account.getId()
        );

        return accountMapper.toResponse(account);
    }

    @Override
    @Transactional
    public void deactivateAccount(Long shipperId) {
        requireValidShipperId(shipperId);
        requireActiveShipper(shipperId);

        PayoutAccount account = accountRepository
                .findActiveByShipperIdForUpdate(shipperId)
                .orElseThrow(this::accountNotFound);

        account.deactivate();

        log.info(
                "Shipper payout account deactivated"
                        + " shipperId={} payoutAccountId={}",
                shipperId,
                account.getId()
        );
    }

    private void requireActiveShipper(Long shipperId) {
        if (!shipperAccountStateQueryService.isActive(
                shipperId
        )) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode
                            .PAYOUT_ACCOUNT_SHIPPER_NOT_ACTIVE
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

    private void requireRequest(
            UpdatePayoutAccountRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Payout account request is required"
            );
        }
    }

    private String maskAccountNumber(
            String accountNumber
    ) {
        int suffixStart = Math.max(
                0,
                accountNumber.length()
                        - MASKED_SUFFIX_LENGTH
        );

        return "******"
                + accountNumber.substring(suffixStart);
    }

    private BusinessException accountNotFound() {
        return new BusinessException(
                HttpStatus.NOT_FOUND,
                ErrorCode.PAYOUT_ACCOUNT_NOT_FOUND
        );
    }
}