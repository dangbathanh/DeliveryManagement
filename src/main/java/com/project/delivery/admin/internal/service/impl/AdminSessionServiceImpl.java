package com.project.delivery.admin.internal.service.impl;

import com.project.delivery.admin.api.service.AdminSessionService;
import com.project.delivery.admin.internal.entity.AdminAccount;
import com.project.delivery.admin.internal.entity.AdminRole;
import com.project.delivery.admin.internal.repository.AdminAccountRepository;
import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminSessionServiceImpl implements AdminSessionService {

    private final RefreshSessionService refreshSessionService;
    private final AdminAccountRepository adminAccountRepository;

    @Override
    @Transactional
    public AuthTokenResponse create(Long adminId) {
        AdminAccount admin = loadAdmin(adminId);

        return refreshSessionService.createSession(
                AccountType.ADMIN,
                toTokenData(admin)
        );
    }

    @Override
    @Transactional
    public AuthTokenResponse rotate(String refreshToken) {
        RefreshTokenAccountData tokenAccount =
                refreshSessionService.getAccountFromRefreshToken(
                        AccountType.ADMIN,
                        refreshToken
                );

        AdminAccount admin = loadAdmin(tokenAccount.accountId());

        return refreshSessionService.rotateSession(
                AccountType.ADMIN,
                refreshToken,
                toTokenData(admin)
        );
    }

    @Override
    public void revoke(String refreshToken) {
        refreshSessionService.revokeSession(AccountType.ADMIN, refreshToken);
    }

    @Override
    public void revokeAll(Long adminId) {
        refreshSessionService.revokeAllSessions(AccountType.ADMIN, adminId);
    }

    private AdminAccount loadAdmin(Long adminId) {
        AdminAccount admin = adminAccountRepository.findByIdForUpdate(adminId)
                .orElseThrow(() -> {
                    revokeAll(adminId);
                    return tokenInvalid();
                });

        if (!admin.isActive()) {
            revokeAll(admin.getId());
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        }

        return admin;
    }

    private AccountTokenData toTokenData(AdminAccount admin) {
        Set<String> roles = admin.getRoles().stream()
                .map(AdminRole::getCode)
                .collect(Collectors.toUnmodifiableSet());

        return new AccountTokenData(
                admin.getId(),
                roles
        );
    }

    private BusinessException tokenInvalid() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, ErrorCode.TOKEN_INVALID);
    }
}
