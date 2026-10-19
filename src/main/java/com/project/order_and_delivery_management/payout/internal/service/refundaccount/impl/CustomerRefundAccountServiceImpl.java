package com.project.order_and_delivery_management.payout.internal.service.refundaccount.impl;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.payout.api.dto.request.UpdateCustomerRefundAccountRequest;
import com.project.order_and_delivery_management.payout.api.dto.response.CustomerRefundAccountResponse;
import com.project.order_and_delivery_management.payout.api.service.CustomerRefundAccountService;
import com.project.order_and_delivery_management.payout.internal.entity.CustomerRefundAccount;
import com.project.order_and_delivery_management.payout.internal.mapper.CustomerRefundAccountMapper;
import com.project.order_and_delivery_management.payout.internal.model.EncryptedPayoutValue;
import com.project.order_and_delivery_management.payout.internal.repository.CustomerRefundAccountRepository;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionContext;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionService;
import com.project.order_and_delivery_management.user.api.service.CustomerAccountStateQueryService;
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
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class CustomerRefundAccountServiceImpl
        implements CustomerRefundAccountService {

    private static final int MASKED_SUFFIX_LENGTH = 4;

    private final CustomerRefundAccountRepository
            accountRepository;
    private final CustomerRefundAccountMapper accountMapper;
    private final PayoutEncryptionService encryptionService;
    private final CustomerAccountStateQueryService
            customerAccountStateQueryService;

    @Override
    @Transactional(readOnly = true)
    public CustomerRefundAccountResponse getAccount(
            Long customerId
    ) {
        requireValidCustomerId(customerId);

        CustomerRefundAccount account = accountRepository
                .findActiveByCustomerId(customerId)
                .orElseThrow(this::accountNotFound);

        return accountMapper.toResponse(account);
    }

    @Override
    @Transactional
    public CustomerRefundAccountResponse replaceAccount(
            Long customerId,
            UpdateCustomerRefundAccountRequest request
    ) {
        requireValidCustomerId(customerId);
        requireRequest(request);
        requireActiveCustomer(customerId);

        String bankBin = request.bankBin().trim();
        String accountNumber =
                request.accountNumber().trim();

        EncryptedPayoutValue encryptedAccountNumber =
                encryptionService.encrypt(
                        accountNumber,
                        PayoutEncryptionContext
                                .forCustomerRefundAccount(
                                        customerId
                                )
                );

        String maskedAccountNumber =
                maskAccountNumber(accountNumber);

        CustomerRefundAccount account = accountRepository
                .findByCustomerIdForUpdate(customerId)
                .orElse(null);

        if (account == null) {
            account = CustomerRefundAccount.create(
                    customerId,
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
                "Customer refund account replaced"
                        + " customerId={} refundAccountId={}",
                customerId,
                account.getId()
        );

        return accountMapper.toResponse(account);
    }

    @Override
    @Transactional
    public void deactivateAccount(Long customerId) {
        requireValidCustomerId(customerId);
        requireActiveCustomer(customerId);

        CustomerRefundAccount account = accountRepository
                .findActiveByCustomerIdForUpdate(customerId)
                .orElseThrow(this::accountNotFound);

        account.deactivate();

        log.info(
                "Customer refund account deactivated"
                        + " customerId={} refundAccountId={}",
                customerId,
                account.getId()
        );
    }

    private void requireActiveCustomer(Long customerId) {
        if (!customerAccountStateQueryService.isActive(
                customerId
        )) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode
                            .CUSTOMER_REFUND_ACCOUNT_CUSTOMER_NOT_ACTIVE
            );
        }
    }

    private void requireValidCustomerId(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero"
            );
        }
    }

    private void requireRequest(
            UpdateCustomerRefundAccountRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Customer refund account request is required"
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
                ErrorCode.CUSTOMER_REFUND_ACCOUNT_NOT_FOUND
        );
    }
}