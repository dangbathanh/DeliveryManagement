package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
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

        Customer customer = loadEligibleCustomer(tokenAccount.accountId());

        return refreshSessionService.rotateSession(
                AccountType.CUSTOMER,
                refreshToken,
                new AccountTokenData(customer.getId(), Set.of())
        );
    }

    @Override
    public void revoke(String refreshToken) {
        refreshSessionService.revokeSession(
                AccountType.CUSTOMER,
                refreshToken
        );
    }

    private Customer loadEligibleCustomer(Long customerId) {
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(this::tokenInvalid);

        customer.restoreExpiredSuspension(Instant.now());
        rejectIneligibleCustomer(customer);

        return customer;
    }

    private void rejectIneligibleCustomer(Customer customer) {
        String errorCode = switch (customer.getAccountStatus()) {
            case ACTIVE -> null;
            case INACTIVE -> ErrorCode.ACCOUNT_INACTIVE;
            case SUSPENDED -> ErrorCode.ACCOUNT_SUSPENDED;
            case BANNED -> ErrorCode.ACCOUNT_BANNED;
        };

        if (errorCode == null) {
            return;
        }

        refreshSessionService.revokeAllSessions(
                AccountType.CUSTOMER,
                customer.getId()
        );

        throw new BusinessException(
                HttpStatus.FORBIDDEN,
                errorCode
        );
    }

    private BusinessException tokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.TOKEN_INVALID
        );
    }
}
