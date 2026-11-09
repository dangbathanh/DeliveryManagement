package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.api.service.CustomerSessionService;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CustomerSessionServiceImpl implements CustomerSessionService {

    private final CustomerRepository customerRepository;
    private final RefreshSessionService refreshSessionService;

    @Override
    @Transactional
    public AuthTokenResponse rotate(String refreshToken) {
        RefreshTokenAccountData tokenAccount =
                refreshSessionService.getAccountFromRefreshToken(
                        AccountType.CUSTOMER,
                        refreshToken
                );

        Customer customer = loadCustomerForSession(
                tokenAccount.accountId()
        );

        return refreshSessionService.rotateSession(
                AccountType.CUSTOMER,
                refreshToken,
                new AccountTokenData(
                        customer.getId(),
                        Set.of()
                )
        );
    }

    @Override
    public void revoke(String refreshToken) {
        refreshSessionService.revokeSession(
                AccountType.CUSTOMER,
                refreshToken
        );
    }

    private Customer loadCustomerForSession(Long customerId) {
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> {
                    refreshSessionService.revokeAllSessions(
                            AccountType.CUSTOMER,
                            customerId
                    );
                    return tokenInvalid();
                });

        customer.restoreExpiredSuspension(Instant.now());

        AccountStatus accountStatus = customer.getAccountStatus();
        rejectRestrictedCustomer(customer.getId(), accountStatus);

        if (accountStatus != AccountStatus.ACTIVE) {
            refreshSessionService.revokeAllSessions(
                    AccountType.CUSTOMER,
                    customer.getId()
            );
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        }

        return customer;
    }

    private void rejectRestrictedCustomer(
            Long customerId,
            AccountStatus accountStatus
    ) {
        if (accountStatus == AccountStatus.SUSPENDED) {
            refreshSessionService.revokeAllSessions(
                    AccountType.CUSTOMER,
                    customerId
            );
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        if (accountStatus == AccountStatus.BANNED) {
            refreshSessionService.revokeAllSessions(
                    AccountType.CUSTOMER,
                    customerId
            );
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_BANNED
            );
        }
    }

    private BusinessException tokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.TOKEN_INVALID
        );
    }

}
